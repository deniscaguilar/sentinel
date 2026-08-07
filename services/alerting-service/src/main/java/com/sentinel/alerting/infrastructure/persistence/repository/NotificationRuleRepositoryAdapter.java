package com.sentinel.alerting.infrastructure.persistence.repository;

import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;
import com.sentinel.alerting.infrastructure.persistence.entity.NotificationRuleEntity;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class NotificationRuleRepositoryAdapter implements NotificationRuleRepositoryPort {

    private final NotificationRuleJpaRepository jpaRepository;

    NotificationRuleRepositoryAdapter(NotificationRuleJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public NotificationRule save(NotificationRule rule) {
        return toDomain(jpaRepository.save(toEntity(rule)));
    }

    @Override
    public List<NotificationRule> findBySiteIdAndIncidentType(UUID siteId, String incidentType) {
        return jpaRepository.findBySiteIdAndIncidentType(siteId, incidentType).stream().map(this::toDomain).toList();
    }

    @Override
    public List<NotificationRule> findBySiteId(UUID siteId) {
        return jpaRepository.findBySiteId(siteId).stream().map(this::toDomain).toList();
    }

    private NotificationRuleEntity toEntity(NotificationRule rule) {
        return new NotificationRuleEntity(
                rule.id(), rule.siteId(), rule.incidentType(), rule.channel(), rule.recipients().toArray(new String[0]));
    }

    private NotificationRule toDomain(NotificationRuleEntity entity) {
        return new NotificationRule(
                entity.getId(), entity.getSiteId(), entity.getIncidentType(), entity.getChannel(), List.of(entity.getRecipients()));
    }
}
