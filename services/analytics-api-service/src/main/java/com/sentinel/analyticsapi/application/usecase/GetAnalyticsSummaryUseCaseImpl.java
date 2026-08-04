package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.GetAnalyticsSummaryUseCase;
import com.sentinel.analyticsapi.application.port.out.AlertQueryFilter;
import com.sentinel.analyticsapi.application.port.out.AlertQueryPort;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.AlertSummary;
import com.sentinel.analyticsapi.domain.model.AnalyticsSummary;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** RF01: indicadores gerais por site — total de incidentes/alertas por tipo/status no período. */
public class GetAnalyticsSummaryUseCaseImpl implements GetAnalyticsSummaryUseCase {

    private final IncidentPageLoader incidentPageLoader;
    private final AlertQueryPort alertQueryPort;
    private final int pageSize;
    private final int maxPages;

    public GetAnalyticsSummaryUseCaseImpl(
            IncidentQueryPort incidentQueryPort, AlertQueryPort alertQueryPort, int pageSize, int maxPages) {
        this.incidentPageLoader = new IncidentPageLoader(incidentQueryPort, pageSize, maxPages);
        this.alertQueryPort = alertQueryPort;
        this.pageSize = pageSize;
        this.maxPages = maxPages;
    }

    @Override
    public AnalyticsSummary getSummary(UUID siteId, Instant from, Instant to) {
        List<IncidentSummary> incidents = incidentPageLoader.loadAll(new IncidentQueryFilter(siteId, null, from, to));
        List<AlertSummary> alerts = loadAllAlerts(new AlertQueryFilter(siteId, null, from, to));

        return new AnalyticsSummary(
                siteId,
                from,
                to,
                incidents.size(),
                countBy(incidents, IncidentSummary::incidentType),
                countBy(incidents, IncidentSummary::status),
                alerts.size(),
                countBy(alerts, AlertSummary::status));
    }

    private List<AlertSummary> loadAllAlerts(AlertQueryFilter filter) {
        List<AlertSummary> all = new ArrayList<>();
        int page = 0;
        while (page < maxPages) {
            PagedResult<AlertSummary> result = alertQueryPort.search(filter, page, pageSize);
            all.addAll(result.content());
            boolean lastPage = result.content().isEmpty() || page + 1 >= result.totalPages();
            if (lastPage) {
                break;
            }
            page++;
        }
        return all;
    }

    private static <T> Map<String, Long> countBy(List<T> items, java.util.function.Function<T, String> classifier) {
        return items.stream().collect(Collectors.groupingBy(classifier, LinkedHashMap::new, Collectors.counting()));
    }
}
