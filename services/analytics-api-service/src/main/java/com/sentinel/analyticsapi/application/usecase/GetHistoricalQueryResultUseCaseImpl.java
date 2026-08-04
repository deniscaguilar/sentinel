package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.GetHistoricalQueryResultUseCase;
import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;

public class GetHistoricalQueryResultUseCaseImpl implements GetHistoricalQueryResultUseCase {

    private final HistoricalEventQueryPort historicalEventQueryPort;

    public GetHistoricalQueryResultUseCaseImpl(HistoricalEventQueryPort historicalEventQueryPort) {
        this.historicalEventQueryPort = historicalEventQueryPort;
    }

    @Override
    public HistoricalQueryResult getResult(String queryExecutionId) {
        return historicalEventQueryPort.fetchResult(queryExecutionId);
    }
}
