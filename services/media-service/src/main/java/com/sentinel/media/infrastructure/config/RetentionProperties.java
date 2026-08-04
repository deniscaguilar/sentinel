package com.sentinel.media.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * RF04: prazos de retenção configuráveis (não hardcoded). Usa {@link Duration}
 * em vez de um inteiro de dias para permitir validar o mecanismo com prazos
 * curtos nos testes de aceitação, conforme o critério de aceite do piloto
 * ("validar mecanismo, não prazo real").
 */
@ConfigurationProperties(prefix = "sentinel.media.retention")
public record RetentionProperties(
        Duration transitionAfter,
        Duration deleteAfter,
        Duration checkInterval) {
}
