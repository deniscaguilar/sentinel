package com.sentinel.eventingestion.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

/**
 * Obtém a chave pública RSA do auth-service (RF03 daquele serviço, {@code GET
 * /api/v1/auth/public-key}) para validar localmente os JWTs, sem chamada
 * síncrona a cada requisição protegida. Mesmo padrão do
 * camera-management-service (ver specs/progress.md, log de decisões).
 *
 * Se {@code sentinel.security.jwt.public-key-path} apontar para um arquivo
 * existente, a chave é lida diretamente dele (útil para testes/ambiente local
 * sem depender de rede) — caso contrário, busca via HTTP em
 * {@code public-key-url}, com novas tentativas em caso de falha. Se todas as
 * tentativas iniciais falharem, o startup não é interrompido: o endpoint de
 * debug (RF06) fica indisponível (401/403) até uma tentativa periódica
 * subsequente ter sucesso.
 */
@Component
public class AuthServicePublicKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(AuthServicePublicKeyProvider.class);
    private static final long RETRY_SCHEDULE_MS = 60_000L;

    private final JwtValidationProperties properties;
    private final RestClient restClient;
    private volatile RSAPublicKey publicKey;

    public AuthServicePublicKeyProvider(JwtValidationProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.create();
        this.publicKey = loadInitial();
    }

    public Optional<RSAPublicKey> currentKey() {
        return Optional.ofNullable(publicKey);
    }

    @Scheduled(fixedDelay = RETRY_SCHEDULE_MS)
    void retryIfMissing() {
        if (publicKey == null) {
            publicKey = fetchFromAuthServiceQuietly();
            if (publicKey != null) {
                log.info("Chave pública do auth-service obtida com sucesso após nova tentativa.");
            }
        }
    }

    private RSAPublicKey loadInitial() {
        Path path = properties.publicKeyPath() != null ? Path.of(properties.publicKeyPath()) : null;
        if (path != null && Files.exists(path)) {
            return loadFromFile(path);
        }
        return fetchWithRetries();
    }

    private RSAPublicKey fetchWithRetries() {
        int attempts = Math.max(1, properties.fetchRetryAttempts());
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                return fetchFromAuthService();
            } catch (RuntimeException e) {
                boolean lastAttempt = attempt == attempts;
                if (lastAttempt) {
                    log.error(
                            "Não foi possível obter a chave pública do auth-service ({}) após {} tentativas — "
                                    + "o endpoint de debug (RF06) ficará indisponível até uma tentativa periódica ter sucesso.",
                            properties.publicKeyUrl(), attempts, e);
                    return null;
                }
                log.warn("Tentativa {}/{} de obter a chave pública do auth-service falhou: {}",
                        attempt, attempts, e.getMessage());
                sleep(properties.fetchRetryBackoff());
            }
        }
        return null;
    }

    private RSAPublicKey fetchFromAuthServiceQuietly() {
        try {
            return fetchFromAuthService();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private RSAPublicKey fetchFromAuthService() {
        AuthPublicKeyDto dto = restClient.get()
                .uri(properties.publicKeyUrl())
                .retrieve()
                .body(AuthPublicKeyDto.class);
        return parsePem(dto.publicKeyPem());
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static RSAPublicKey loadFromFile(Path path) {
        try {
            return parsePem(Files.readString(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler chave pública RSA em " + path, e);
        }
    }

    private static RSAPublicKey parsePem(String pem) {
        String base64 = pem.lines()
                .filter(line -> !line.startsWith("-----"))
                .reduce("", String::concat);
        byte[] keyBytes = Base64.getDecoder().decode(base64);
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(keyBytes));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Chave pública RSA inválida", e);
        }
    }

    private record AuthPublicKeyDto(String algorithm, String publicKeyPem) {
    }
}
