package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.AlertQueryPort;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.AlertSummary;
import com.sentinel.analyticsapi.domain.model.AnalyticsSummary;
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

/** RF01: indicadores gerais por site — total de incidentes/alertas por tipo/status. */
class GetAnalyticsSummaryUseCaseImplTest {

    private final IncidentQueryPort incidentQueryPort = mock(IncidentQueryPort.class);
    private final AlertQueryPort alertQueryPort = mock(AlertQueryPort.class);
    private final GetAnalyticsSummaryUseCaseImpl useCase =
            new GetAnalyticsSummaryUseCaseImpl(incidentQueryPort, alertQueryPort, 200, 50);

    @Test
    void agregaIncidentesEAlertasPorTipoEStatus() {
        UUID siteId = UUID.randomUUID();
        Instant now = Instant.now();
        List<IncidentSummary> incidents = List.of(
                incident("object.abandoned", "OPEN"),
                incident("object.abandoned", "CLOSED"),
                incident("person.loitering", "OPEN"));
        List<AlertSummary> alerts = List.of(alert("SENT"), alert("SENT"), alert("FAILED"));

        when(incidentQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(incidents, 0, 200, incidents.size(), 1));
        when(alertQueryPort.search(any(), anyInt(), anyInt()))
                .thenReturn(new PagedResult<>(alerts, 0, 200, alerts.size(), 1));

        AnalyticsSummary summary = useCase.getSummary(siteId, now.minusSeconds(3600), now);

        assertThat(summary.totalIncidents()).isEqualTo(3);
        assertThat(summary.incidentsByType()).containsEntry("object.abandoned", 2L).containsEntry("person.loitering", 1L);
        assertThat(summary.incidentsByStatus()).containsEntry("OPEN", 2L).containsEntry("CLOSED", 1L);
        assertThat(summary.totalAlerts()).isEqualTo(3);
        assertThat(summary.alertsByStatus()).containsEntry("SENT", 2L).containsEntry("FAILED", 1L);
    }

    private static IncidentSummary incident(String type, String status) {
        Instant now = Instant.now();
        return new IncidentSummary(UUID.randomUUID(), type, UUID.randomUUID(), UUID.randomUUID(), now, now, 1, status, null, null);
    }

    private static AlertSummary alert(String status) {
        return new AlertSummary(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "email", "ops@example.com", status, null, null, null);
    }
}
