package com.sentinel.auditcompliance.application.port.out;

import java.time.Instant;
import java.util.UUID;

/** Filtros opcionais de {@code GET /api/v1/audit/log} (RF02) — {@code null} significa "sem filtro". */
public record AuditLogFilter(UUID actorUserId, String action, Instant from, Instant to) {

    public static AuditLogFilter none() {
        return new AuditLogFilter(null, null, null, null);
    }
}
