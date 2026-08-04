package com.sentinel.eventingestion.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * event-ingestion-service não emite tokens, apenas valida localmente (via
 * chave pública) os tokens emitidos pelo auth-service — mesmo padrão do
 * camera-management-service (ver specs/progress.md, log de decisões).
 */
@ConfigurationProperties(prefix = "sentinel.security.jwt")
public record JwtValidationProperties(
        String publicKeyUrl,
        String publicKeyPath,
        int fetchRetryAttempts,
        Duration fetchRetryBackoff) {
}
