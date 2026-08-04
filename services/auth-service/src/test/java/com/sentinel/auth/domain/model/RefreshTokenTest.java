package com.sentinel.auth.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenTest {

    private final Instant now = Instant.parse("2026-08-02T12:00:00Z");

    @Test
    void isExpiredWhenNowIsAfterExpiresAt() {
        RefreshToken token = tokenExpiringAt(now.minus(1, ChronoUnit.SECONDS));

        assertThat(token.isExpired(now)).isTrue();
        assertThat(token.isValid(now)).isFalse();
    }

    @Test
    void isNotExpiredWhenNowIsBeforeExpiresAt() {
        RefreshToken token = tokenExpiringAt(now.plus(1, ChronoUnit.DAYS));

        assertThat(token.isExpired(now)).isFalse();
        assertThat(token.isValid(now)).isTrue();
    }

    @Test
    void isNotValidWhenRevokedEvenIfNotExpired() {
        RefreshToken token = tokenExpiringAt(now.plus(1, ChronoUnit.DAYS)).revoke();

        assertThat(token.isValid(now)).isFalse();
    }

    @Test
    void revokeReturnsNewInstanceWithRevokedTrue() {
        RefreshToken token = tokenExpiringAt(now.plus(1, ChronoUnit.DAYS));

        RefreshToken revoked = token.revoke();

        assertThat(revoked.revoked()).isTrue();
        assertThat(token.revoked()).isFalse();
    }

    private RefreshToken tokenExpiringAt(Instant expiresAt) {
        return new RefreshToken(UUID.randomUUID(), UUID.randomUUID(), "hash", expiresAt, false);
    }
}
