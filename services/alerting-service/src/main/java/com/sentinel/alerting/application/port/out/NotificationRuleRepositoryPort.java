package com.sentinel.alerting.application.port.out;

import com.sentinel.alerting.domain.model.NotificationRule;

import java.util.List;
import java.util.UUID;

public interface NotificationRuleRepositoryPort {

    NotificationRule save(NotificationRule rule);

    /** RF02: regra(s) configurada(s) para o site/tipo de incidente — pode haver mais de um canal configurado. */
    List<NotificationRule> findBySiteIdAndIncidentType(UUID siteId, String incidentType);

    /** Todas as regras cadastradas para um site, independente do tipo de incidente — consumido pelo dashboard. */
    List<NotificationRule> findBySiteId(UUID siteId);
}
