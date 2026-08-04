package com.sentinel.alerting.application.port.out;

import com.sentinel.alerting.domain.model.AlertStatus;

import java.time.Instant;
import java.util.UUID;

/** Filtros opcionais de {@code GET /api/v1/alerts} (RF04) — {@code null} significa "sem filtro". Filtra por {@code sentAt}. */
public record AlertFilter(UUID siteId, AlertStatus status, Instant from, Instant to) {

    public static AlertFilter none() {
        return new AlertFilter(null, null, null, null);
    }
}
