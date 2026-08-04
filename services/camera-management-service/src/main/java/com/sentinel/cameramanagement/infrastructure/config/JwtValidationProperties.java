package com.sentinel.cameramanagement.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * RNF02: câmera-management-service não emite tokens, apenas valida localmente
 * (via chave pública) os tokens emitidos pelo auth-service — RF03 daquele
 * serviço (ver specs/progress.md, log de decisões do auth-service).
 */
@ConfigurationProperties(prefix = "sentinel.security.jwt")
public record JwtValidationProperties(
        String publicKeyUrl,
        String publicKeyPath,
        int fetchRetryAttempts,
        Duration fetchRetryBackoff) {
}
