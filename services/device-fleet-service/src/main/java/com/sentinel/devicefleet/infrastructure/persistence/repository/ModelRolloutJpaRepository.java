package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.infrastructure.persistence.entity.ModelRolloutEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ModelRolloutJpaRepository extends JpaRepository<ModelRolloutEntity, UUID> {
}
