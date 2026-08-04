package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.ListIncidentsUseCase;
import com.sentinel.correlationenrichment.application.port.in.PagedResult;
import com.sentinel.correlationenrichment.application.port.out.IncidentFilter;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.Incident;

public class ListIncidentsUseCaseImpl implements ListIncidentsUseCase {

    private final IncidentRepositoryPort incidentRepository;

    public ListIncidentsUseCaseImpl(IncidentRepositoryPort incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Override
    public PagedResult<Incident> list(IncidentFilter filter, int page, int size) {
        return new PagedResult<>(incidentRepository.search(filter, page, size), page, size, incidentRepository.count(filter));
    }
}
