package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.ProcessValidatedEventUseCase;
import com.sentinel.correlationenrichment.application.port.out.IncidentAlertPublisherPort;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.Incident;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;

import java.time.Clock;

/** RF01-RF05: orquestra a correlação/dedup de um evento validado e a publicação de alerta quando elegível. */
public class ProcessValidatedEventUseCaseImpl implements ProcessValidatedEventUseCase {

    private final IncidentRepositoryPort incidentRepository;
    private final RuleConfigRepositoryPort ruleConfigRepository;
    private final IncidentAlertPublisherPort alertPublisher;
    private final Clock clock;

    public ProcessValidatedEventUseCaseImpl(
            IncidentRepositoryPort incidentRepository,
            RuleConfigRepositoryPort ruleConfigRepository,
            IncidentAlertPublisherPort alertPublisher,
            Clock clock) {
        this.incidentRepository = incidentRepository;
        this.ruleConfigRepository = ruleConfigRepository;
        this.alertPublisher = alertPublisher;
        this.clock = clock;
    }

    @Override
    public void process(ValidatedEvent event) {
        RuleConfig rule = ruleConfigRepository.findByEventType(event.eventType())
                .orElseGet(() -> RuleConfig.defaults(event.eventType()));

        Incident incident = incidentRepository.correlate(event, rule);

        if (incident.isEligibleForAlert() && rule.isSatisfiedBy(incident)) {
            Incident alerted = incidentRepository.save(incident.alerted(clock.instant()));
            alertPublisher.publish(alerted);
        }
    }
}
