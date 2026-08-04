package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.GetPeopleFlowUseCase;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;
import com.sentinel.analyticsapi.domain.model.PeopleFlowPoint;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * RF02: série temporal de contagem de pessoas, derivada dos incidentes
 * {@code person.count} do correlation-enrichment-service. Cada incidente
 * desse tipo já é uma janela de correlação contínua (RF02/RF03 daquele
 * serviço) — este ponto de série usa {@code metadata.count} do evento mais
 * recente absorvido (campo {@code count}, contrato do edge-agent) e
 * {@code lastEventAt} como instante. Granularidade limitada pela janela de
 * dedup daquele serviço, não por frame — ver Log de decisões.
 */
public class GetPeopleFlowUseCaseImpl implements GetPeopleFlowUseCase {

    private static final String PERSON_COUNT_TYPE = "person.count";
    private static final String METADATA_COUNT_FIELD = "count";

    private final IncidentPageLoader incidentPageLoader;

    public GetPeopleFlowUseCaseImpl(IncidentQueryPort incidentQueryPort, int pageSize, int maxPages) {
        this.incidentPageLoader = new IncidentPageLoader(incidentQueryPort, pageSize, maxPages);
    }

    @Override
    public List<PeopleFlowPoint> getPeopleFlow(UUID siteId, UUID cameraId, Instant from, Instant to) {
        List<IncidentSummary> incidents = incidentPageLoader.loadAll(new IncidentQueryFilter(siteId, null, from, to));
        return incidents.stream()
                .filter(incident -> PERSON_COUNT_TYPE.equals(incident.incidentType()))
                .filter(incident -> cameraId == null || cameraId.equals(incident.cameraId()))
                .map(GetPeopleFlowUseCaseImpl::toPoint)
                .sorted(Comparator.comparing(PeopleFlowPoint::timestamp))
                .toList();
    }

    private static PeopleFlowPoint toPoint(IncidentSummary incident) {
        int count = extractCount(incident);
        return new PeopleFlowPoint(incident.lastEventAt(), incident.cameraId(), count);
    }

    private static int extractCount(IncidentSummary incident) {
        if (incident.metadata() == null) {
            return 0;
        }
        Object rawValue = incident.metadata().get(METADATA_COUNT_FIELD);
        return rawValue instanceof Number number ? number.intValue() : 0;
    }
}
