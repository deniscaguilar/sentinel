package com.sentinel.auth.infrastructure.persistence.repository;

import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class PersistenceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @TempDir
    static Path tempKeysDir;

    @DynamicPropertySource
    static void jwtKeyPaths(DynamicPropertyRegistry registry) {
        registry.add("sentinel.auth.jwt.private-key-path", () -> tempKeysDir.resolve("private.pem").toString());
        registry.add("sentinel.auth.jwt.public-key-path", () -> tempKeysDir.resolve("public.pem").toString());
    }

    @Autowired
    private UserRepositoryPort userRepository;
    @Autowired
    private RefreshTokenRepositoryPort refreshTokenRepository;

    @Test
    void savesAndReloadsUserByEmail() {
        User user = new User(UUID.randomUUID(), "persist@sentinel.local", "hash", Role.OPERADOR, true,
                Instant.now().truncatedTo(ChronoUnit.MICROS));

        userRepository.save(user);

        Optional<User> reloaded = userRepository.findByEmail("persist@sentinel.local");
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().role()).isEqualTo(Role.OPERADOR);
        assertThat(userRepository.existsByEmail("persist@sentinel.local")).isTrue();
    }

    @Test
    void savesAndReloadsRefreshTokenByHash() {
        User user = new User(UUID.randomUUID(), "refresh-owner@sentinel.local", "hash", Role.ADMIN, true,
                Instant.now().truncatedTo(ChronoUnit.MICROS));
        userRepository.save(user);

        RefreshToken token = new RefreshToken(UUID.randomUUID(), user.id(), "unique-hash-value",
                Instant.now().plusSeconds(3600).truncatedTo(ChronoUnit.MICROS), false);
        refreshTokenRepository.save(token);

        Optional<RefreshToken> reloaded = refreshTokenRepository.findByTokenHash("unique-hash-value");
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().userId()).isEqualTo(user.id());
        assertThat(reloaded.get().revoked()).isFalse();
    }

    @Test
    void listsUsersWithPagination() {
        for (int i = 0; i < 3; i++) {
            userRepository.save(new User(UUID.randomUUID(), "page" + i + "@sentinel.local", "hash",
                    Role.VISUALIZADOR, true, Instant.now().truncatedTo(ChronoUnit.MICROS)));
        }

        List<User> firstPage = userRepository.findAll(0, 2);

        assertThat(firstPage).hasSize(2);
        assertThat(userRepository.count()).isGreaterThanOrEqualTo(3);
    }
}
