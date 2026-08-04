package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.domain.model.NotificationRule;

/** RF02: cadastra a regra de destinatário(s) por site/tipo de incidente (config, não hardcoded). */
public interface CreateNotificationRuleUseCase {

    NotificationRule create(NotificationRuleCommand command);
}
