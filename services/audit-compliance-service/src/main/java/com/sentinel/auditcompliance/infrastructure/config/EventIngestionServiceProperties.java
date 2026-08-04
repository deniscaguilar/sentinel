package com.sentinel.auditcompliance.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * RF03/RF04: integração com o contrato de retenção em lote do
 * event-ingestion-service — {@code GET /api/v1/events/retention-inventory} e
 * {@code DELETE /api/v1/events/retention?olderThan=}, definido nesta sessão
 * (ver RawEventRetentionAdapter e specs/progress.md, Log de decisões: esses
 * dois endpoints ainda não existem no event-ingestion-service). Mesmo motivo
 * de {@code token} descrito em {@link MediaServiceProperties}.
 */
@ConfigurationProperties(prefix = "sentinel.integration.event-ingestion-service")
public record EventIngestionServiceProperties(String baseUrl, Duration connectTimeout, Duration readTimeout, String token) {
}
