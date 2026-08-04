package com.sentinel.analyticsapi.application.port.out;

import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryRequest;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;

/** RF05: consulta assíncrona sobre dados históricos de eventos via Athena/S3. */
public interface HistoricalEventQueryPort {

    HistoricalQueryHandle startQuery(HistoricalQueryRequest request);

    HistoricalQueryResult fetchResult(String queryExecutionId);
}
