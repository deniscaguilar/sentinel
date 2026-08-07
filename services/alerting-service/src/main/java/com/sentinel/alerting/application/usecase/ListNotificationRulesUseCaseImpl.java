package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.in.ListNotificationRulesUseCase;
import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.domain.model.NotificationRule;

import java.util.List;
import java.util.UUID;

public class ListNotificationRulesUseCaseImpl implements ListNotificationRulesUseCase {

    private final NotificationRuleRepositoryPort ruleRepository;

    public ListNotificationRulesUseCaseImpl(NotificationRuleRepositoryPort ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public List<NotificationRule> listBySite(UUID siteId) {
        return ruleRepository.findBySiteId(siteId);
    }
}
