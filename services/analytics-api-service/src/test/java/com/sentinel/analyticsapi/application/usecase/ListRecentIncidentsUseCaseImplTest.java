package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.MediaLinkPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;
import com.sentinel.analyticsapi.domain.model.RecentIncident;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** RF03: listagem de incidentes recentes com link para mídia associada. */
class ListRecentIncidentsUseCaseImplTest {

    private final IncidentQueryPort incidentQueryPort = mock(IncidentQueryPort.class);
    private final MediaLinkPort mediaLinkPort = mock(MediaLinkPort.class);
    private final ListRecentIncidentsUseCaseImpl useCase =
            new ListRecentIncidentsUseCaseImpl(incidentQueryPort, mediaLinkPort);

    @Test
    void resolveMediaViewUrlAPartirDoUltimoEventoDoIncidente() {
        UUID siteId = UUID.randomUUID();
        IncidentSummary incident = incident(siteId);
        UUID firstEventId = UUID.randomUUID();
        UUID lastEventId = UUID.randomUUID();

        when(incidentQueryPort.search(eq(new com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter(siteId, null, null, null)), eq(0), eq(10)))
                .thenReturn(new PagedResult<>(List.of(incident), 0, 10, 1, 1));
        when(incidentQueryPort.findEventIds(incident.id())).thenReturn(List.of(firstEventId, lastEventId));
        when(mediaLinkPort.tryGetViewUrl(lastEventId)).thenReturn(Optional.of("https://media.example/view"));

        List<RecentIncident> result = useCase.listRecent(siteId, 10);

        assertThat(result).singleElement().satisfies(recent -> {
            assertThat(recent.incident()).isEqualTo(incident);
            assertThat(recent.mediaViewUrl()).isEqualTo("https://media.example/view");
        });
    }

    @Test
    void mediaViewUrlNuloQuandoIncidenteNaoTemEventosVinculados() {
        UUID siteId = UUID.randomUUID();
        IncidentSummary incident = incident(siteId);

        when(incidentQueryPort.search(eq(new com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter(siteId, null, null, null)), eq(0), eq(10)))
                .thenReturn(new PagedResult<>(List.of(incident), 0, 10, 1, 1));
        when(incidentQueryPort.findEventIds(incident.id())).thenReturn(List.of());

        List<RecentIncident> result = useCase.listRecent(siteId, 10);

        assertThat(result).singleElement().extracting(RecentIncident::mediaViewUrl).isNull();
    }

    private static IncidentSummary incident(UUID siteId) {
        Instant now = Instant.now();
        return new IncidentSummary(UUID.randomUUID(), "object.abandoned", siteId, UUID.randomUUID(), now, now, 1, "OPEN", null, null);
    }
}
