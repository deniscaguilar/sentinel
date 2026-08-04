package com.sentinel.analyticsapi.infrastructure.web.dto;

import com.sentinel.analyticsapi.domain.model.PeopleFlowPoint;

import java.time.Instant;
import java.util.UUID;

/** RF02: um ponto da série temporal de contagem de pessoas/fluxo. */
public record PeopleFlowPointResponse(Instant timestamp, UUID cameraId, int count) {

    public static PeopleFlowPointResponse from(PeopleFlowPoint point) {
        return new PeopleFlowPointResponse(point.timestamp(), point.cameraId(), point.count());
    }
}
