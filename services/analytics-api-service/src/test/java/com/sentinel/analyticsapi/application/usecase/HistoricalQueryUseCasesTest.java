package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryRequest;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;
import com.sentinel.analyticsapi.domain.model.QueryState;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** RF05: consulta histórica assíncrona via Athena/S3 — usecases delegam diretamente à porta. */
class HistoricalQueryUseCasesTest {

    private final HistoricalEventQueryPort historicalEventQueryPort = mock(HistoricalEventQueryPort.class);

    @Test
    void startDelegaParaAPortaComOsParametrosRecebidos() {
        UUID siteId = UUID.randomUUID();
        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        HistoricalQueryHandle handle = new HistoricalQueryHandle("abc-123", QueryState.QUEUED);
        when(historicalEventQueryPort.startQuery(new HistoricalQueryRequest(siteId, from, to))).thenReturn(handle);

        StartHistoricalQueryUseCaseImpl useCase = new StartHistoricalQueryUseCaseImpl(historicalEventQueryPort);
        HistoricalQueryHandle result = useCase.start(siteId, from, to);

        assertThat(result).isEqualTo(handle);
    }

    @Test
    void getResultDelegaParaAPortaComOQueryExecutionId() {
        HistoricalQueryResult expected =
                new HistoricalQueryResult("abc-123", QueryState.SUCCEEDED, List.of("event_type"), List.of(), null);
        when(historicalEventQueryPort.fetchResult("abc-123")).thenReturn(expected);

        GetHistoricalQueryResultUseCaseImpl useCase = new GetHistoricalQueryResultUseCaseImpl(historicalEventQueryPort);
        HistoricalQueryResult result = useCase.getResult("abc-123");

        assertThat(result).isEqualTo(expected);
    }
}
