package com.sentinel.analyticsapi.application.port.in;

import java.time.Instant;
import java.util.UUID;

/** RF04: {@code GET /api/v1/analytics/export?site_id=&from=&to=&format=csv}. */
public interface ExportIncidentsCsvUseCase {

    String exportCsv(UUID siteId, Instant from, Instant to);
}
