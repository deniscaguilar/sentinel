package com.sentinel.correlationenrichment.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF03: representa um ou mais eventos correlatos (mesmo tipo, mesma câmera,
 * ocorrendo dentro da janela de dedup configurada em {@link RuleConfig})
 * agrupados em uma única ocorrência. {@code metadata} é sempre a metadata do
 * evento mais recente absorvido — é ela que {@link RuleConfig#isSatisfiedBy}
 * inspeciona para decidir elegibilidade de alerta (RF04), já que campos como
 * {@code stationary_seconds}/{@code duration_seconds} crescem a cada novo
 * evento correlacionado.
 */
public record Incident(
        UUID id,
        EventType incidentType,
        UUID siteId,
        UUID cameraId,
        Instant firstEventAt,
        Instant lastEventAt,
        int eventCount,
        IncidentStatus status,
        Map<String, Object> metadata,
        Instant alertedAt) {

    public static Incident open(
            UUID id, EventType incidentType, UUID siteId, UUID cameraId, Instant detectedAt, Map<String, Object> metadata) {
        return new Incident(id, incidentType, siteId, cameraId, detectedAt, detectedAt, 1, IncidentStatus.OPEN, metadata, null);
    }

    /** RF02/RF03: absorve mais um evento correlato no mesmo incidente, em vez de criar um novo. */
    public Incident correlate(Instant detectedAt, Map<String, Object> metadata) {
        Instant newLastEventAt = detectedAt.isAfter(lastEventAt) ? detectedAt : lastEventAt;
        return new Incident(id, incidentType, siteId, cameraId, firstEventAt, newLastEventAt, eventCount + 1, status, metadata, alertedAt);
    }

    public Incident alerted(Instant when) {
        return new Incident(id, incidentType, siteId, cameraId, firstEventAt, lastEventAt, eventCount, status, metadata, when);
    }

    public Incident closed() {
        return new Incident(id, incidentType, siteId, cameraId, firstEventAt, lastEventAt, eventCount, IncidentStatus.CLOSED, metadata, alertedAt);
    }

    /** RF02: um evento é correlato deste incidente se estiver aberto e dentro da janela de dedup em relação ao último evento absorvido. */
    public boolean isCorrelatable(Instant candidateDetectedAt, Duration dedupWindow) {
        if (status != IncidentStatus.OPEN) {
            return false;
        }
        Duration distance = Duration.between(lastEventAt, candidateDetectedAt).abs();
        return distance.compareTo(dedupWindow) <= 0;
    }

    /** RF05: um incidente só é publicado para o alerting-service uma única vez. */
    public boolean isEligibleForAlert() {
        return alertedAt == null;
    }
}
