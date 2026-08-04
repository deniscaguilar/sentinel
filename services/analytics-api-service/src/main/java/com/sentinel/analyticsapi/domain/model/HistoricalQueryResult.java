package com.sentinel.analyticsapi.domain.model;

import java.util.List;
import java.util.Map;

/**
 * RF05: resultado (parcial ou final) de uma consulta histórica. {@code rows}
 * só é preenchido quando {@code state == SUCCEEDED}; {@code failureReason}
 * só quando {@code state == FAILED}.
 */
public record HistoricalQueryResult(
        String queryExecutionId,
        QueryState state,
        List<String> columns,
        List<Map<String, String>> rows,
        String failureReason) {
}
