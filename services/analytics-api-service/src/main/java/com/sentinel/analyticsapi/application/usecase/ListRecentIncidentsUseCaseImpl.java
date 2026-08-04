package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.ListRecentIncidentsUseCase;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.MediaLinkPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;
import com.sentinel.analyticsapi.domain.model.RecentIncident;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * RF03: listagem de incidentes recentes com link para mídia associada. A
 * página 0 do correlation-enrichment-service já vem ordenada por
 * {@code lastEventAt} decrescente (comportamento padrão daquele serviço, ver
 * IncidentRepositoryAdapter), então "recente" é simplesmente a primeira
 * página com {@code size = limit}, sem filtro adicional.
 *
 * Para cada incidente, o link de mídia é resolvido a partir do último
 * event_id vinculado (RF03: "melhor esforço" — a ordem retornada por
 * {@code findLinkedEventIds} não tem um ORDER BY explícito no
 * correlation-enrichment-service, mas na prática reflete a ordem de
 * absorção). Um incidente sem mídia (ex.: {@code person.count}, que nunca
 * gera evidência) ou com media-service indisponível aparece com
 * {@code mediaViewUrl = null} — não interrompe a listagem (RNF01).
 */
public class ListRecentIncidentsUseCaseImpl implements ListRecentIncidentsUseCase {

    private final IncidentQueryPort incidentQueryPort;
    private final MediaLinkPort mediaLinkPort;

    public ListRecentIncidentsUseCaseImpl(IncidentQueryPort incidentQueryPort, MediaLinkPort mediaLinkPort) {
        this.incidentQueryPort = incidentQueryPort;
        this.mediaLinkPort = mediaLinkPort;
    }

    @Override
    public List<RecentIncident> listRecent(UUID siteId, int limit) {
        PagedResult<IncidentSummary> page =
                incidentQueryPort.search(new IncidentQueryFilter(siteId, null, null, null), 0, limit);
        return page.content().stream().map(this::toRecentIncident).toList();
    }

    private RecentIncident toRecentIncident(IncidentSummary incident) {
        List<UUID> eventIds = incidentQueryPort.findEventIds(incident.id());
        String mediaViewUrl = eventIds.isEmpty()
                ? null
                : mediaLinkPort.tryGetViewUrl(eventIds.getLast()).orElse(null);
        return new RecentIncident(incident, mediaViewUrl);
    }
}
