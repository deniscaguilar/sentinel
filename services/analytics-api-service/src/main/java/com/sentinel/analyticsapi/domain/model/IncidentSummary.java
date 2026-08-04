package com.sentinel.analyticsapi.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Espelha (client-side) um incidente exposto por {@code GET /api/v1/incidents}
 * do correlation-enrichment-service (RF06 daquele spec) — este serviço não
 * possui tabela própria de incidentes, apenas lê e agrega.
 */
public record IncidentSummary(
        UUID id,
        String incidentType,
        UUID siteId,
        UUID cameraId,
        Instant firstEventAt,
        Instant lastEventAt,
        int eventCount,
        String status,
        Map<String, Object> metadata,
        Instant alertedAt) {
}
