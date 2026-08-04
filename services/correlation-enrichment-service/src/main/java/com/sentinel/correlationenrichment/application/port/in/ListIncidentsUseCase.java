package com.sentinel.correlationenrichment.application.port.in;

import com.sentinel.correlationenrichment.application.port.out.IncidentFilter;
import com.sentinel.correlationenrichment.domain.model.Incident;

/** RF06: {@code GET /api/v1/incidents?site_id=&status=&from=&to=}, consumido pelo analytics-api-service. */
public interface ListIncidentsUseCase {

    PagedResult<Incident> list(IncidentFilter filter, int page, int size);
}
