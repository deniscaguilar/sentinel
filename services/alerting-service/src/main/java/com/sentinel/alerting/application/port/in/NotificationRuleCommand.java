package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.domain.model.NotificationChannel;

import java.util.List;
import java.util.UUID;

public record NotificationRuleCommand(UUID siteId, String incidentType, NotificationChannel channel, List<String> recipients) {
}
