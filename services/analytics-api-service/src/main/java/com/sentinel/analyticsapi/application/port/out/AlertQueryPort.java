package com.sentinel.analyticsapi.application.port.out;

import com.sentinel.analyticsapi.domain.model.AlertSummary;

/**
 * Consulta o alerting-service (RF04 daquele spec) — este serviço nunca acessa
 * o schema {@code alerting} diretamente.
 */
public interface AlertQueryPort {

    PagedResult<AlertSummary> search(AlertQueryFilter filter, int page, int size);
}
