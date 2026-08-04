package com.sentinel.alerting.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF01: incidente alertável recebido da fila {@code alerting-inbound},
 * publicada pelo correlation-enrichment-service (contrato definido na sessão
 * daquele serviço, ver specs/progress.md — Log de decisões, 03/08/2026):
 * {incident_id, incident_type, site_id, camera_id, first_event_at,
 * last_event_at, event_count, metadata}.
 */
public record IncidentAlert(
        UUID incidentId,
        String incidentType,
        UUID siteId,
        UUID cameraId,
        Instant firstEventAt,
        Instant lastEventAt,
        int eventCount,
        Map<String, Object> metadata) {
}
