package com.sentinel.auth.infrastructure.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    @Test
    void allowsUpToMaxAttemptsThenBlocks() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-08-02T12:00:00Z"));
        Clock clock = clockControlledBy(now);
        LoginRateLimiter limiter = new LoginRateLimiter(new LoginRateLimitProperties(3, Duration.ofMinutes(1)), clock);

        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
        assertThat(limiter.tryAcquire("1.2.3.4")).isFalse();
    }

    @Test
    void tracksDifferentKeysIndependently() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-08-02T12:00:00Z"));
        Clock clock = clockControlledBy(now);
        LoginRateLimiter limiter = new LoginRateLimiter(new LoginRateLimitProperties(1, Duration.ofMinutes(1)), clock);

        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
        assertThat(limiter.tryAcquire("5.6.7.8")).isTrue();
        assertThat(limiter.tryAcquire("1.2.3.4")).isFalse();
    }

    @Test
    void resetsAfterWindowElapses() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-08-02T12:00:00Z"));
        Clock clock = clockControlledBy(now);
        LoginRateLimiter limiter = new LoginRateLimiter(new LoginRateLimitProperties(1, Duration.ofMinutes(1)), clock);

        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
        assertThat(limiter.tryAcquire("1.2.3.4")).isFalse();

        now.set(now.get().plus(Duration.ofMinutes(1)));

        assertThat(limiter.tryAcquire("1.2.3.4")).isTrue();
    }

    private Clock clockControlledBy(AtomicReference<Instant> now) {
        return new Clock() {
            @Override
            public java.time.ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now.get();
            }
        };
    }
}
