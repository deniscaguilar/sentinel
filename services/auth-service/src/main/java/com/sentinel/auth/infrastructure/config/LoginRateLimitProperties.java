package com.sentinel.auth.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "sentinel.auth.login-rate-limit")
public record LoginRateLimitProperties(int maxAttempts, Duration window) {
}
