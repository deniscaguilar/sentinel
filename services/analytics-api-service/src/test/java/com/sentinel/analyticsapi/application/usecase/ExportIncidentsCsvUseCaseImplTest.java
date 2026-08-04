package com.sentinel.analyticsapi.application.usecase;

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
import static org.mockito.Mockito.when;

/** RF04: exportação de relatório de incidentes em CSV para um intervalo de datas. */
class ExportIncidentsCsvUseCaseImplTest {

    private final IncidentQueryPort incidentQueryPort = mock(IncidentQueryPort.class);
    private final ExportIncidentsCsvUseCaseImpl useCase = new ExportIncidentsCsvUseCaseImpl(incidentQueryPort, 200, 50);

    @Test
    void geraCsvComCabecalhoEUmaLinhaPorIncidente() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();
        UUID incidentId = UUID.randomUUID();
        Instant firstEventAt = Instant.parse("2026-08-01T10:00:00Z");
        Instant lastEventAt = Instant.parse("2026-08-01T10:05:00Z");
        IncidentSummary incident = new IncidentSummary(
                incidentId, "object.abandoned", siteId, cameraId, firstEventAt, lastEventAt, 3, "CLOSED", null, null);

        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(List.of(incident), 0, 200, 1, 1));

        String csv = useCase.exportCsv(siteId, firstEventAt.minusSeconds(60), lastEventAt.plusSeconds(60));

        String[] lines = csv.split("\n");
        assertThat(lines[0]).isEqualTo("id,incident_type,site_id,camera_id,first_event_at,last_event_at,event_count,status,alerted_at");
        assertThat(lines[1]).isEqualTo(String.join(
                ",", incidentId.toString(), "object.abandoned", siteId.toString(), cameraId.toString(),
                firstEventAt.toString(), lastEventAt.toString(), "3", "CLOSED", ""));
    }

    @Test
    void camposComVirgulaSaoEnvolvidosEmAspas() {
        UUID siteId = UUID.randomUUID();
        Instant now = Instant.now();
        IncidentSummary incident = new IncidentSummary(
                UUID.randomUUID(), "tipo,com,virgula", siteId, null, now, now, 1, "OPEN", null, null);
        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(List.of(incident), 0, 200, 1, 1));

        String csv = useCase.exportCsv(siteId, now.minusSeconds(1), now.plusSeconds(1));

        assertThat(csv).contains("\"tipo,com,virgula\"");
    }
}
