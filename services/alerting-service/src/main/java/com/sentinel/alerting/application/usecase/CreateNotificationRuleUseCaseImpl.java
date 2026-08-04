package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.in.CreateNotificationRuleUseCase;
import com.sentinel.alerting.application.port.in.NotificationRuleCommand;
import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.domain.model.NotificationRule;

import java.util.UUID;

/** RF02: cadastra destinatário(s) por site/tipo de incidente. */
public class CreateNotificationRuleUseCaseImpl implements CreateNotificationRuleUseCase {

    private final NotificationRuleRepositoryPort ruleRepository;

    public CreateNotificationRuleUseCaseImpl(NotificationRuleRepositoryPort ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public NotificationRule create(NotificationRuleCommand command) {
        if (command.recipients() == null || command.recipients().isEmpty()) {
            throw new IllegalArgumentException("recipients não pode ser vazio");
        }
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), command.siteId(), command.incidentType(), command.channel(), command.recipients());
        return ruleRepository.save(rule);
    }
}
