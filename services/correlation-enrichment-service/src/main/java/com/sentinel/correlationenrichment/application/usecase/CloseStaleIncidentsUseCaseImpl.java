package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.CloseStaleIncidentsUseCase;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

import java.time.Clock;
import java.time.Instant;

public class CloseStaleIncidentsUseCaseImpl implements CloseStaleIncidentsUseCase {

    private final IncidentRepositoryPort incidentRepository;
    private final RuleConfigRepositoryPort ruleConfigRepository;
    private final Clock clock;

    public CloseStaleIncidentsUseCaseImpl(
            IncidentRepositoryPort incidentRepository, RuleConfigRepositoryPort ruleConfigRepository, Clock clock) {
        this.incidentRepository = incidentRepository;
        this.ruleConfigRepository = ruleConfigRepository;
        this.clock = clock;
    }

    @Override
    public int closeStale() {
        int closed = 0;
        for (RuleConfig rule : ruleConfigRepository.findAll()) {
            Instant cutoff = clock.instant().minus(rule.dedupWindow());
            closed += incidentRepository.closeStale(rule.eventType(), cutoff);
        }
        return closed;
    }
}
