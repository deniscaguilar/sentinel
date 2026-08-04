package com.sentinel.analyticsapi.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Espelha (client-side) um alerta exposto por {@code GET /api/v1/alerts} do
 * alerting-service (RF04 daquele spec) — usado para os indicadores gerais
 * (RF01) por site.
 */
public record AlertSummary(
        UUID id,
        UUID incidentId,
        UUID siteId,
        String channel,
        String recipient,
        String status,
        Instant sentAt,
        Instant acknowledgedAt,
        UUID acknowledgedBy) {
}
