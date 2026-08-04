package com.sentinel.analyticsapi.infrastructure.web.dto;

import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;

import java.util.List;
import java.util.Map;

/** RF05: estado/resultado de uma consulta histórica já iniciada. */
public record HistoricalQueryResultResponse(
        String queryExecutionId,
        String status,
        List<String> columns,
        List<Map<String, String>> rows,
        String failureReason) {

    public static HistoricalQueryResultResponse from(HistoricalQueryResult result) {
        return new HistoricalQueryResultResponse(
                result.queryExecutionId(),
                result.state().name(),
                result.columns(),
                result.rows(),
                result.failureReason());
    }
}
