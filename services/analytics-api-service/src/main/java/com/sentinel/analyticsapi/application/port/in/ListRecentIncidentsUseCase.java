package com.sentinel.analyticsapi.application.port.in;

import com.sentinel.analyticsapi.domain.model.RecentIncident;

import java.util.List;
import java.util.UUID;

/** RF03: {@code GET /api/v1/analytics/incidents/recent?site_id=&limit=}. */
public interface ListRecentIncidentsUseCase {

    List<RecentIncident> listRecent(UUID siteId, int limit);
}
