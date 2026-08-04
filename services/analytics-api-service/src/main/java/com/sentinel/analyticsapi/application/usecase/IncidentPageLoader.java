package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import java.util.ArrayList;
import java.util.List;

/**
 * O endpoint de incidentes do correlation-enrichment-service é paginado e não
 * filtra por {@code incident_type}/{@code camera_id} (ver
 * {@link IncidentQueryFilter}) — usado por RF01/RF02/RF04, que precisam do
 * conjunto completo de incidentes do período para agregar/filtrar
 * client-side. {@code maxPages} é uma salvaguarda para não paginar
 * indefinidamente se o período pedido for muito amplo.
 */
class IncidentPageLoader {

    private final IncidentQueryPort incidentQueryPort;
    private final int pageSize;
    private final int maxPages;

    IncidentPageLoader(IncidentQueryPort incidentQueryPort, int pageSize, int maxPages) {
        this.incidentQueryPort = incidentQueryPort;
        this.pageSize = pageSize;
        this.maxPages = maxPages;
    }

    List<IncidentSummary> loadAll(IncidentQueryFilter filter) {
        List<IncidentSummary> all = new ArrayList<>();
        int page = 0;
        while (page < maxPages) {
            PagedResult<IncidentSummary> result = incidentQueryPort.search(filter, page, pageSize);
            all.addAll(result.content());
            boolean lastPage = result.content().isEmpty() || page + 1 >= result.totalPages();
            if (lastPage) {
                break;
            }
            page++;
        }
        return all;
    }
}
