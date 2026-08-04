package com.sentinel.analyticsapi.infrastructure.web.dto;

import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;

/** RF05/RNF01: retornado imediatamente — o frontend deve tratar como relatório em carregamento, não chamada síncrona. */
public record HistoricalQueryStartResponse(String queryExecutionId, String status) {

    public static HistoricalQueryStartResponse from(HistoricalQueryHandle handle) {
        return new HistoricalQueryStartResponse(handle.queryExecutionId(), handle.state().name());
    }
}
