package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.FindIncidentUseCase;
import com.sentinel.correlationenrichment.application.port.in.IncidentDetail;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;

import java.util.Optional;
import java.util.UUID;

public class FindIncidentUseCaseImpl implements FindIncidentUseCase {

    private final IncidentRepositoryPort incidentRepository;

    public FindIncidentUseCaseImpl(IncidentRepositoryPort incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Override
    public Optional<IncidentDetail> findById(UUID id) {
        return incidentRepository.findById(id)
                .map(incident -> new IncidentDetail(incident, incidentRepository.findLinkedEventIds(id)));
    }
}
