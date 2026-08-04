package com.sentinel.eventingestion.infrastructure.persistence.repository;

import com.sentinel.eventingestion.infrastructure.persistence.entity.RawEventEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

interface RawEventJpaRepository extends JpaRepository<RawEventEntity, UUID>, JpaSpecificationExecutor<RawEventEntity> {
}
