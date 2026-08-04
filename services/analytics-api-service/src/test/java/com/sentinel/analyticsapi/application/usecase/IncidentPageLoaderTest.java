package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IncidentPageLoaderTest {

    private final IncidentQueryPort incidentQueryPort = mock(IncidentQueryPort.class);

    @Test
    void percorreTodasAsPaginasAteEsgotarTotalPages() {
        IncidentSummary page0Item = incidentSummary();
        IncidentSummary page1Item = incidentSummary();
        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(List.of(page0Item), 0, 1, 2, 2))
                .thenReturn(new PagedResult<>(List.of(page1Item), 1, 1, 2, 2));

        IncidentPageLoader loader = new IncidentPageLoader(incidentQueryPort, 1, 50);
        List<IncidentSummary> all = loader.loadAll(new IncidentQueryFilter(UUID.randomUUID(), null, null, null));

        assertThat(all).containsExactly(page0Item, page1Item);
        verify(incidentQueryPort, times(2)).search(any(), anyInt(), anyInt());
    }

    @Test
    void paraDeBuscarQuandoAtingeMaxPagesMesmoComMaisPaginasDisponiveis() {
        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(List.of(incidentSummary()), 0, 1, 10, 10));

        IncidentPageLoader loader = new IncidentPageLoader(incidentQueryPort, 1, 3);
        List<IncidentSummary> all = loader.loadAll(new IncidentQueryFilter(UUID.randomUUID(), null, null, null));

        assertThat(all).hasSize(3);
        verify(incidentQueryPort, times(3)).search(any(), anyInt(), anyInt());
    }

    private static IncidentSummary incidentSummary() {
        Instant now = Instant.now();
        return new IncidentSummary(
                UUID.randomUUID(), "object.abandoned", UUID.randomUUID(), UUID.randomUUID(), now, now, 1, "OPEN", null, null);
    }
}
