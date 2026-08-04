package com.sentinel.auth.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Carrega o par de chaves RSA usado para assinar/validar os JWTs (RNF02). Se os
 * arquivos configurados não existirem, gera um novo par e o persiste em disco —
 * conveniente para o piloto (instância única), mas produção deve fornecer chaves
 * já existentes via {@code sentinel.auth.jwt.*-key-path}.
 */
@Component
public class RsaKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(RsaKeyProvider.class);
    private static final int RSA_KEY_SIZE = 2048;
    private static final int PEM_LINE_LENGTH = 64;

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final String publicKeyPem;

    public RsaKeyProvider(JwtProperties jwtProperties) {
        Path privateKeyPath = Path.of(jwtProperties.privateKeyPath());
        Path publicKeyPath = Path.of(jwtProperties.publicKeyPath());

        if (Files.exists(privateKeyPath) && Files.exists(publicKeyPath)) {
            this.privateKey = loadPrivateKey(privateKeyPath);
            this.publicKey = loadPublicKey(publicKeyPath);
        } else {
            log.warn("Chaves RSA não encontradas ({}, {}) — gerando novo par para uso local/piloto. "
                    + "Em produção, forneça chaves persistentes via sentinel.auth.jwt.*-key-path.",
                    privateKeyPath, publicKeyPath);
            KeyPair keyPair = generateKeyPair();
            this.privateKey = (RSAPrivateKey) keyPair.getPrivate();
            this.publicKey = (RSAPublicKey) keyPair.getPublic();
            persistKeys(privateKeyPath, publicKeyPath, keyPair);
        }
        this.publicKeyPem = toPem("PUBLIC KEY", publicKey.getEncoded());
    }

    public RSAPrivateKey privateKey() {
        return privateKey;
    }

    public RSAPublicKey publicKey() {
        return publicKey;
    }

    public String publicKeyPem() {
        return publicKeyPem;
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(RSA_KEY_SIZE);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo RSA não disponível nesta JVM", e);
        }
    }

    private static void persistKeys(Path privateKeyPath, Path publicKeyPath, KeyPair keyPair) {
        try {
            createParentDirs(privateKeyPath);
            createParentDirs(publicKeyPath);
            Files.writeString(privateKeyPath, toPem("PRIVATE KEY", keyPair.getPrivate().getEncoded()));
            Files.writeString(publicKeyPath, toPem("PUBLIC KEY", keyPair.getPublic().getEncoded()));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar chaves RSA geradas em " + privateKeyPath, e);
        }
    }

    private static void createParentDirs(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private static RSAPrivateKey loadPrivateKey(Path path) {
        try {
            byte[] keyBytes = decodePem(Files.readString(path));
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPrivateKey) keyFactory.generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler chave privada RSA em " + path, e);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Chave privada RSA inválida em " + path, e);
        }
    }

    private static RSAPublicKey loadPublicKey(Path path) {
        try {
            byte[] keyBytes = decodePem(Files.readString(path));
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(keyBytes));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler chave pública RSA em " + path, e);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Chave pública RSA inválida em " + path, e);
        }
    }

    private static byte[] decodePem(String pem) {
        String base64 = pem.lines()
                .filter(line -> !line.startsWith("-----"))
                .reduce("", String::concat);
        return Base64.getDecoder().decode(base64);
    }

    private static String toPem(String type, byte[] derBytes) {
        String base64 = Base64.getEncoder().encodeToString(derBytes);
        StringBuilder pem = new StringBuilder();
        pem.append("-----BEGIN ").append(type).append("-----\n");
        for (int i = 0; i < base64.length(); i += PEM_LINE_LENGTH) {
            pem.append(base64, i, Math.min(i + PEM_LINE_LENGTH, base64.length())).append('\n');
        }
        pem.append("-----END ").append(type).append("-----\n");
        return pem.toString();
    }
}
