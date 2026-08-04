package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.EventType;

import java.time.Instant;
import java.util.UUID;

/** Filtros opcionais de {@code GET /api/v1/events} (RF06) — {@code null} significa "sem filtro". */
public record RawEventFilter(UUID siteId, UUID cameraId, EventType eventType, Instant from, Instant to) {

    public static RawEventFilter none() {
        return new RawEventFilter(null, null, null, null, null);
    }
}
