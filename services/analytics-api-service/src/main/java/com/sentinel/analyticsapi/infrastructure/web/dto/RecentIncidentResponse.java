package com.sentinel.analyticsapi.infrastructure.web.dto;

import com.sentinel.analyticsapi.domain.model.RecentIncident;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** RF03: um incidente recente com link (opcional) para a mídia associada. */
public record RecentIncidentResponse(
        UUID id,
        String incidentType,
        UUID siteId,
        UUID cameraId,
        Instant firstEventAt,
        Instant lastEventAt,
        int eventCount,
        String status,
        Map<String, Object> metadata,
        Instant alertedAt,
        String mediaViewUrl) {

    public static RecentIncidentResponse from(RecentIncident recentIncident) {
        var incident = recentIncident.incident();
        return new RecentIncidentResponse(
                incident.id(),
                incident.incidentType(),
                incident.siteId(),
                incident.cameraId(),
                incident.firstEventAt(),
                incident.lastEventAt(),
                incident.eventCount(),
                incident.status(),
                incident.metadata(),
                incident.alertedAt(),
                recentIncident.mediaViewUrl());
    }
}
