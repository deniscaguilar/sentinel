package com.sentinel.alerting.infrastructure.persistence.repository;

import com.sentinel.alerting.infrastructure.persistence.entity.AlertEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

interface AlertJpaRepository extends JpaRepository<AlertEntity, UUID>, JpaSpecificationExecutor<AlertEntity> {
}
