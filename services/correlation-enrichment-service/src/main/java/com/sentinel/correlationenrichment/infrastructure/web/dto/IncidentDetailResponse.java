package com.sentinel.correlationenrichment.infrastructure.web.dto;

import com.sentinel.correlationenrichment.application.port.in.IncidentDetail;

import java.util.List;
import java.util.UUID;

/** Critério de aceite: "incidente aparece corretamente vinculado aos eventos que o originaram". */
public record IncidentDetailResponse(IncidentResponse incident, List<UUID> eventIds) {

    public static IncidentDetailResponse from(IncidentDetail detail) {
        return new IncidentDetailResponse(IncidentResponse.from(detail.incident()), detail.eventIds());
    }
}
