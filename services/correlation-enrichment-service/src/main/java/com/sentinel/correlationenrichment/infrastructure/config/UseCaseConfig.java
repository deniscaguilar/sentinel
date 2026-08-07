package com.sentinel.correlationenrichment.infrastructure.config;

import com.sentinel.correlationenrichment.application.port.in.CloseStaleIncidentsUseCase;
import com.sentinel.correlationenrichment.application.port.in.FindIncidentUseCase;
import com.sentinel.correlationenrichment.application.port.in.ListIncidentsUseCase;
import com.sentinel.correlationenrichment.application.port.in.ListRuleConfigsUseCase;
import com.sentinel.correlationenrichment.application.port.in.ProcessValidatedEventUseCase;
import com.sentinel.correlationenrichment.application.port.in.UpdateRuleConfigUseCase;
import com.sentinel.correlationenrichment.application.port.out.IncidentAlertPublisherPort;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.application.usecase.CloseStaleIncidentsUseCaseImpl;
import com.sentinel.correlationenrichment.application.usecase.FindIncidentUseCaseImpl;
import com.sentinel.correlationenrichment.application.usecase.ListIncidentsUseCaseImpl;
import com.sentinel.correlationenrichment.application.usecase.ListRuleConfigsUseCaseImpl;
import com.sentinel.correlationenrichment.application.usecase.ProcessValidatedEventUseCaseImpl;
import com.sentinel.correlationenrichment.application.usecase.UpdateRuleConfigUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações
 * Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ProcessValidatedEventUseCase processValidatedEventUseCase(
            IncidentRepositoryPort incidentRepository,
            RuleConfigRepositoryPort ruleConfigRepository,
            IncidentAlertPublisherPort alertPublisher,
            Clock clock) {
        return new ProcessValidatedEventUseCaseImpl(incidentRepository, ruleConfigRepository, alertPublisher, clock);
    }

    @Bean
    public ListIncidentsUseCase listIncidentsUseCase(IncidentRepositoryPort incidentRepository) {
        return new ListIncidentsUseCaseImpl(incidentRepository);
    }

    @Bean
    public FindIncidentUseCase findIncidentUseCase(IncidentRepositoryPort incidentRepository) {
        return new FindIncidentUseCaseImpl(incidentRepository);
    }

    @Bean
    public UpdateRuleConfigUseCase updateRuleConfigUseCase(RuleConfigRepositoryPort ruleConfigRepository) {
        return new UpdateRuleConfigUseCaseImpl(ruleConfigRepository);
    }

    @Bean
    public ListRuleConfigsUseCase listRuleConfigsUseCase(RuleConfigRepositoryPort ruleConfigRepository) {
        return new ListRuleConfigsUseCaseImpl(ruleConfigRepository);
    }

    @Bean
    public CloseStaleIncidentsUseCase closeStaleIncidentsUseCase(
            IncidentRepositoryPort incidentRepository, RuleConfigRepositoryPort ruleConfigRepository, Clock clock) {
        return new CloseStaleIncidentsUseCaseImpl(incidentRepository, ruleConfigRepository, clock);
    }
}
