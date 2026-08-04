package com.sentinel.correlationenrichment.infrastructure.persistence.repository;

import com.sentinel.correlationenrichment.infrastructure.persistence.entity.IncidentEventEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface IncidentEventJpaRepository extends JpaRepository<IncidentEventEntity, UUID> {

    List<IncidentEventEntity> findByIncidentId(UUID incidentId);

    boolean existsByIncidentIdAndEventId(UUID incidentId, UUID eventId);
}
