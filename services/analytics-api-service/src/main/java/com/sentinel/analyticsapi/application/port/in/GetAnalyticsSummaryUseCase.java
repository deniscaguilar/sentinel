package com.sentinel.analyticsapi.application.port.in;

import com.sentinel.analyticsapi.domain.model.AnalyticsSummary;

import java.time.Instant;
import java.util.UUID;

/** RF01: {@code GET /api/v1/analytics/summary?site_id=&from=&to=}. */
public interface GetAnalyticsSummaryUseCase {

    AnalyticsSummary getSummary(UUID siteId, Instant from, Instant to);
}
