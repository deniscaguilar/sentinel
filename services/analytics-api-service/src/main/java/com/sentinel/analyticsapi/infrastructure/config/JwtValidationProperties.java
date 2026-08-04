package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * analytics-api-service não emite tokens, apenas valida localmente (via
 * chave pública) os tokens emitidos pelo auth-service — mesmo padrão de
 * camera-management-service/event-ingestion-service/media-service.
 */
@ConfigurationProperties(prefix = "sentinel.security.jwt")
public record JwtValidationProperties(
        String publicKeyUrl,
        String publicKeyPath,
        int fetchRetryAttempts,
        Duration fetchRetryBackoff) {
}
