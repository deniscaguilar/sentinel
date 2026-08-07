package com.sentinel.auth.infrastructure.config;

import com.sentinel.auth.application.port.out.IssuedToken;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-02T12:00:00Z");

    @Test
    void issuesTokenThatValidatesBackToSameClaims(@TempDir Path tempDir) {
        RsaKeyProvider keyProvider = keyProvider(tempDir);
        JwtProperties properties = jwtProperties();
        JwtTokenService jwtTokenService = new JwtTokenService(keyProvider, properties, Clock.fixed(NOW, ZoneOffset.UTC));
        User user = new User(UUID.randomUUID(), "admin@sentinel.local", "hash", Role.ADMIN, true, NOW,
                UUID.randomUUID());

        IssuedToken issued = jwtTokenService.issueAccessToken(user);
        Claims claims = jwtTokenService.validate(issued.token());

        assertThat(claims.getSubject()).isEqualTo(user.id().toString());
        assertThat(JwtTokenService.roleClaim(claims)).isEqualTo("ADMIN");
        assertThat(JwtTokenService.tenantIdClaim(claims)).isEqualTo(user.tenantId().toString());
        assertThat(issued.expiresAt()).isEqualTo(NOW.plus(properties.accessTokenTtl()));
    }

    @Test
    void rejectsExpiredToken(@TempDir Path tempDir) {
        RsaKeyProvider keyProvider = keyProvider(tempDir);
        JwtProperties properties = jwtProperties();
        User user = new User(UUID.randomUUID(), "admin@sentinel.local", "hash", Role.ADMIN, true, NOW,
                UUID.randomUUID());

        JwtTokenService issuer = new JwtTokenService(keyProvider, properties, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.issueAccessToken(user).token();

        Instant wellAfterExpiry = NOW.plus(properties.accessTokenTtl()).plus(Duration.ofMinutes(1));
        JwtTokenService validatorInTheFuture = new JwtTokenService(
                keyProvider, properties, Clock.fixed(wellAfterExpiry, ZoneOffset.UTC));

        assertThatThrownBy(() -> validatorInTheFuture.validate(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    private RsaKeyProvider keyProvider(Path tempDir) {
        return new RsaKeyProvider(new JwtProperties(
                tempDir.resolve("private.pem").toString(),
                tempDir.resolve("public.pem").toString(),
                Duration.ofMinutes(15),
                Duration.ofDays(7)));
    }

    private JwtProperties jwtProperties() {
        return new JwtProperties("unused", "unused", Duration.ofMinutes(15), Duration.ofDays(7));
    }
}
