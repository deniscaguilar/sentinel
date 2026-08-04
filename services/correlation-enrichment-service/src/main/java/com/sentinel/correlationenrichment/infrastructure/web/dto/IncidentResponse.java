package com.sentinel.correlationenrichment.infrastructure.web.dto;

import com.sentinel.correlationenrichment.domain.model.Incident;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record IncidentResponse(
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

    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(
                incident.id(),
                incident.incidentType().wireValue(),
                incident.siteId(),
                incident.cameraId(),
                incident.firstEventAt(),
                incident.lastEventAt(),
                incident.eventCount(),
                incident.status().name(),
                incident.metadata(),
                incident.alertedAt());
    }
}
