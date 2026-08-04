package com.sentinel.analyticsapi.application.port.in;

import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;

import java.time.Instant;
import java.util.UUID;

/** RF05: inicia uma consulta assíncrona sobre dados históricos (Athena/S3). */
public interface StartHistoricalQueryUseCase {

    HistoricalQueryHandle start(UUID siteId, Instant from, Instant to);
}
