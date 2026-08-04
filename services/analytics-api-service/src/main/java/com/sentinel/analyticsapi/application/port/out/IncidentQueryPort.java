package com.sentinel.analyticsapi.application.port.out;

import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import java.util.List;
import java.util.UUID;

/**
 * Consulta o correlation-enrichment-service (RF06 daquele spec) — este
 * serviço nunca acessa o schema {@code correlation} diretamente (regra de
 * dependência entre serviços, specs/00-overview.md).
 */
public interface IncidentQueryPort {

    PagedResult<IncidentSummary> search(IncidentQueryFilter filter, int page, int size);

    /** IDs dos eventos que originaram o incidente (RF03: base para localizar mídia associada). */
    List<UUID> findEventIds(UUID incidentId);
}
