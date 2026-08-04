package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.StartHistoricalQueryUseCase;
import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryRequest;

import java.time.Instant;
import java.util.UUID;

public class StartHistoricalQueryUseCaseImpl implements StartHistoricalQueryUseCase {

    private final HistoricalEventQueryPort historicalEventQueryPort;

    public StartHistoricalQueryUseCaseImpl(HistoricalEventQueryPort historicalEventQueryPort) {
        this.historicalEventQueryPort = historicalEventQueryPort;
    }

    @Override
    public HistoricalQueryHandle start(UUID siteId, Instant from, Instant to) {
        return historicalEventQueryPort.startQuery(new HistoricalQueryRequest(siteId, from, to));
    }
}
