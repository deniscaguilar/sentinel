package com.sentinel.analyticsapi.infrastructure.web.dto;

import com.sentinel.analyticsapi.domain.model.AnalyticsSummary;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** RF01: indicadores gerais por site. */
public record SummaryResponse(
        UUID siteId,
        Instant from,
        Instant to,
        long totalIncidents,
        Map<String, Long> incidentsByType,
        Map<String, Long> incidentsByStatus,
        long totalAlerts,
        Map<String, Long> alertsByStatus) {

    public static SummaryResponse from(AnalyticsSummary summary) {
        return new SummaryResponse(
                summary.siteId(),
                summary.from(),
                summary.to(),
                summary.totalIncidents(),
                summary.incidentsByType(),
                summary.incidentsByStatus(),
                summary.totalAlerts(),
                summary.alertsByStatus());
    }
}
