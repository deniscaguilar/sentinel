package com.sentinel.alerting.infrastructure.persistence.repository;

import com.sentinel.alerting.infrastructure.persistence.entity.NotificationRuleEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface NotificationRuleJpaRepository extends JpaRepository<NotificationRuleEntity, UUID> {

    List<NotificationRuleEntity> findBySiteIdAndIncidentType(UUID siteId, String incidentType);

    List<NotificationRuleEntity> findBySiteId(UUID siteId);
}
