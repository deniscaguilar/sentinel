package com.sentinel.analyticsapi.application.port.out;

import java.time.Instant;
import java.util.UUID;

/**
 * O endpoint {@code GET /api/v1/incidents} do correlation-enrichment-service
 * (RF06 daquele spec) não aceita filtro por {@code incident_type} nem por
 * {@code camera_id} — a filtragem por esses campos é feita neste serviço,
 * client-side, sobre a página já obtida (ver Log de decisões).
 */
public record IncidentQueryFilter(UUID siteId, String status, Instant from, Instant to) {
}
