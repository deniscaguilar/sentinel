package com.sentinel.analyticsapi.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF01: indicadores gerais por site — total de incidentes por tipo/status no
 * período, mais o total de alertas por status (extensão sobre a redação
 * literal do RF01, já que alerting-service está listado nas Integrações do
 * spec como fonte de "indicadores gerais").
 */
public record AnalyticsSummary(
        UUID siteId,
        Instant from,
        Instant to,
        long totalIncidents,
        Map<String, Long> incidentsByType,
        Map<String, Long> incidentsByStatus,
        long totalAlerts,
        Map<String, Long> alertsByStatus) {
}
