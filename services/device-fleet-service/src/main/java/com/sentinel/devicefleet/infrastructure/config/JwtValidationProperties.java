package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * device-fleet-service não emite tokens, apenas valida localmente (via chave pública)
 * os tokens emitidos pelo auth-service — mesmo padrão dos demais serviços (ver
 * specs/progress.md, Log de decisões).
 */
@ConfigurationProperties(prefix = "sentinel.security.jwt")
public record JwtValidationProperties(
        String publicKeyUrl,
        String publicKeyPath,
        int fetchRetryAttempts,
        Duration fetchRetryBackoff) {
}
