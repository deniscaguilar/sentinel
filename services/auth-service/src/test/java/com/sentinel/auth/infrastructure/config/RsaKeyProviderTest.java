package com.sentinel.auth.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RsaKeyProviderTest {

    @Test
    void generatesAndPersistsKeysWhenFilesDoNotExist(@TempDir Path tempDir) throws Exception {
        Path privateKeyPath = tempDir.resolve("private.pem");
        Path publicKeyPath = tempDir.resolve("public.pem");
        JwtProperties properties = new JwtProperties(
                privateKeyPath.toString(), publicKeyPath.toString(), Duration.ofMinutes(15), Duration.ofDays(7));

        RsaKeyProvider provider = new RsaKeyProvider(properties);

        assertThat(Files.exists(privateKeyPath)).isTrue();
        assertThat(Files.exists(publicKeyPath)).isTrue();
        assertThat(provider.publicKeyPem()).contains("BEGIN PUBLIC KEY");
    }

    @Test
    void loadsExistingKeysInsteadOfGeneratingNewOnes(@TempDir Path tempDir) throws Exception {
        Path privateKeyPath = tempDir.resolve("private.pem");
        Path publicKeyPath = tempDir.resolve("public.pem");
        JwtProperties properties = new JwtProperties(
                privateKeyPath.toString(), publicKeyPath.toString(), Duration.ofMinutes(15), Duration.ofDays(7));

        RsaKeyProvider first = new RsaKeyProvider(properties);
        RsaKeyProvider second = new RsaKeyProvider(properties);

        assertThat(second.publicKey()).isEqualTo(first.publicKey());
        assertThat(second.privateKey()).isEqualTo(first.privateKey());
    }
}
