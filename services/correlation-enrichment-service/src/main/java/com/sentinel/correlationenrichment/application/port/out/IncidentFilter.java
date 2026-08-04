package com.sentinel.correlationenrichment.application.port.out;

import com.sentinel.correlationenrichment.domain.model.IncidentStatus;

import java.time.Instant;
import java.util.UUID;

/** Filtros opcionais de {@code GET /api/v1/incidents} (RF06) — {@code null} significa "sem filtro". Filtra por {@code last_event_at}. */
public record IncidentFilter(UUID siteId, IncidentStatus status, Instant from, Instant to) {

    public static IncidentFilter none() {
        return new IncidentFilter(null, null, null, null);
    }
}
