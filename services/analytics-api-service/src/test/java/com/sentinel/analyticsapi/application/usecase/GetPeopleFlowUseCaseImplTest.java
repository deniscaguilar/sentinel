package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;
import com.sentinel.analyticsapi.domain.model.PeopleFlowPoint;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** RF02: série temporal de contagem de pessoas — deriva de incidentes person.count. */
class GetPeopleFlowUseCaseImplTest {

    private final IncidentQueryPort incidentQueryPort = mock(IncidentQueryPort.class);
    private final GetPeopleFlowUseCaseImpl useCase = new GetPeopleFlowUseCaseImpl(incidentQueryPort, 200, 50);

    @Test
    void filtraPorTipoPersonCountECameraOrdenandoPorInstante() {
        UUID siteId = UUID.randomUUID();
        UUID cameraA = UUID.randomUUID();
        UUID cameraB = UUID.randomUUID();
        Instant t1 = Instant.now().minus(2, ChronoUnit.HOURS);
        Instant t2 = Instant.now().minus(1, ChronoUnit.HOURS);

        IncidentSummary laterPersonCountCameraA = personCount(cameraA, t2, 7);
        IncidentSummary earlierPersonCountCameraA = personCount(cameraA, t1, 3);
        IncidentSummary personCountCameraB = personCount(cameraB, t1, 5);
        IncidentSummary otherType = new IncidentSummary(
                UUID.randomUUID(), "object.abandoned", siteId, cameraA, t1, t1, 1, "OPEN", Map.of(), null);

        when(incidentQueryPort.search(any(), anyInt(), anyInt())).thenReturn(new PagedResult<>(
                List.of(laterPersonCountCameraA, earlierPersonCountCameraA, personCountCameraB, otherType),
                0, 200, 4, 1));

        List<PeopleFlowPoint> flow = useCase.getPeopleFlow(siteId, cameraA, t1.minusSeconds(60), t2.plusSeconds(60));

        assertThat(flow).extracting(PeopleFlowPoint::count).containsExactly(3, 7);
        assertThat(flow).extracting(PeopleFlowPoint::timestamp).containsExactly(t1, t2);
    }

    @Test
    void contagemZeroQuandoMetadataNaoTemCampoCount() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();
        Instant now = Instant.now();
        IncidentSummary semCampoCount = new IncidentSummary(
                UUID.randomUUID(), "person.count", siteId, cameraId, now, now, 1, "OPEN", Map.of(), null);
        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(List.of(semCampoCount), 0, 200, 1, 1));

        List<PeopleFlowPoint> flow = useCase.getPeopleFlow(siteId, null, now.minusSeconds(1), now.plusSeconds(1));

        assertThat(flow).singleElement().extracting(PeopleFlowPoint::count).isEqualTo(0);
    }

    private static IncidentSummary personCount(UUID cameraId, Instant lastEventAt, int count) {
        return new IncidentSummary(
                UUID.randomUUID(), "person.count", UUID.randomUUID(), cameraId,
                lastEventAt, lastEventAt, 1, "OPEN", Map.of("count", count), null);
    }
}
