package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.domain.model.NotificationRule;

import java.util.List;
import java.util.UUID;

/** Lista as regras de notificação já cadastradas para um site — consumido pelo dashboard (specs/11-dashboard-spec.md). */
public interface ListNotificationRulesUseCase {

    List<NotificationRule> listBySite(UUID siteId);
}
