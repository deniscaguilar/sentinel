package com.sentinel.alerting.infrastructure.web.dto;

import com.sentinel.alerting.domain.model.NotificationRule;

import java.util.List;
import java.util.UUID;

public record NotificationRuleResponse(UUID id, UUID siteId, String incidentType, String channel, List<String> recipients) {

    public static NotificationRuleResponse from(NotificationRule rule) {
        return new NotificationRuleResponse(
                rule.id(), rule.siteId(), rule.incidentType(), rule.channel().wireValue(), rule.recipients());
    }
}
