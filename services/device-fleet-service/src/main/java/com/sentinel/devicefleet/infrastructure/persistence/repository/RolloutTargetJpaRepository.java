package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.infrastructure.persistence.entity.RolloutTargetEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface RolloutTargetJpaRepository extends JpaRepository<RolloutTargetEntity, UUID> {

    List<RolloutTargetEntity> findByRolloutId(UUID rolloutId);
}
