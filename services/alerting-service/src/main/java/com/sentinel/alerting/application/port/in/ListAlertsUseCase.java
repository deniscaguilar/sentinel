package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.application.port.out.AlertFilter;
import com.sentinel.alerting.domain.model.Alert;

/** RF04: consulta do histórico de alertas enviados, consumido pelo analytics-api-service. */
public interface ListAlertsUseCase {

    PagedResult<Alert> list(AlertFilter filter, int page, int size);
}
