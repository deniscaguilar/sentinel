package com.sentinel.alerting.infrastructure.web.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** RF02: corpo de {@code POST /api/v1/notification-rules}. */
public record NotificationRuleRequest(
        @NotNull UUID siteId,
        @NotNull String incidentType,
        @NotNull String channel,
        @NotEmpty List<String> recipients) {
}
