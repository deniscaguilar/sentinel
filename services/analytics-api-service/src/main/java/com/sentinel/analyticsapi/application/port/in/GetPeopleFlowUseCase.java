package com.sentinel.analyticsapi.application.port.in;

import com.sentinel.analyticsapi.domain.model.PeopleFlowPoint;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF02: {@code GET /api/v1/analytics/people-flow?site_id=&camera_id=&from=&to=}. */
public interface GetPeopleFlowUseCase {

    List<PeopleFlowPoint> getPeopleFlow(UUID siteId, UUID cameraId, Instant from, Instant to);
}
