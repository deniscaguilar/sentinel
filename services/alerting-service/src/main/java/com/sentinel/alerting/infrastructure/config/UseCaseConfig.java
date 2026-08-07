package com.sentinel.alerting.infrastructure.config;

import com.sentinel.alerting.application.port.in.AcknowledgeAlertUseCase;
import com.sentinel.alerting.application.port.in.CreateNotificationRuleUseCase;
import com.sentinel.alerting.application.port.in.ListAlertsUseCase;
import com.sentinel.alerting.application.port.in.ListNotificationRulesUseCase;
import com.sentinel.alerting.application.port.in.ProcessIncidentUseCase;
import com.sentinel.alerting.application.port.out.AlertDeadLetterPublisherPort;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationSenderPort;
import com.sentinel.alerting.application.usecase.AcknowledgeAlertUseCaseImpl;
import com.sentinel.alerting.application.usecase.CreateNotificationRuleUseCaseImpl;
import com.sentinel.alerting.application.usecase.ListAlertsUseCaseImpl;
import com.sentinel.alerting.application.usecase.ListNotificationRulesUseCaseImpl;
import com.sentinel.alerting.application.usecase.ProcessIncidentUseCaseImpl;
import com.sentinel.alerting.application.usecase.RetryPolicy;
import com.sentinel.alerting.application.usecase.Sleeper;
import com.sentinel.alerting.domain.model.NotificationChannel;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    public ProcessIncidentUseCase processIncidentUseCase(
            NotificationRuleRepositoryPort ruleRepository,
            AlertRepositoryPort alertRepository,
            List<NotificationSenderPort> senders,
            AlertDeadLetterPublisherPort deadLetterPublisher,
            RetryProperties retryProperties,
            Clock clock) {
        Map<NotificationChannel, NotificationSenderPort> sendersByChannel =
                senders.stream().collect(Collectors.toMap(NotificationSenderPort::channel, Function.identity()));
        RetryPolicy retryPolicy = new RetryPolicy(retryProperties.maxAttempts(), retryProperties.initialBackoff());
        return new ProcessIncidentUseCaseImpl(
                ruleRepository, alertRepository, sendersByChannel, deadLetterPublisher, retryPolicy, Sleeper.real(), clock);
    }

    @Bean
    public AcknowledgeAlertUseCase acknowledgeAlertUseCase(AlertRepositoryPort alertRepository, Clock clock) {
        return new AcknowledgeAlertUseCaseImpl(alertRepository, clock);
    }

    @Bean
    public ListAlertsUseCase listAlertsUseCase(AlertRepositoryPort alertRepository) {
        return new ListAlertsUseCaseImpl(alertRepository);
    }

    @Bean
    public CreateNotificationRuleUseCase createNotificationRuleUseCase(NotificationRuleRepositoryPort ruleRepository) {
        return new CreateNotificationRuleUseCaseImpl(ruleRepository);
    }

    @Bean
    public ListNotificationRulesUseCase listNotificationRulesUseCase(NotificationRuleRepositoryPort ruleRepository) {
        return new ListNotificationRulesUseCaseImpl(ruleRepository);
    }
}
