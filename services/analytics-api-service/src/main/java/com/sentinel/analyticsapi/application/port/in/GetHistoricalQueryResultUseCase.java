package com.sentinel.analyticsapi.application.port.in;

import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;

/** RF05: consulta o estado/resultado de uma consulta histórica já iniciada. */
public interface GetHistoricalQueryResultUseCase {

    HistoricalQueryResult getResult(String queryExecutionId);
}
