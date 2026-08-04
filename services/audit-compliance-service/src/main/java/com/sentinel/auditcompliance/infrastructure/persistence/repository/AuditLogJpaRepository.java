package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.infrastructure.persistence.entity.AuditLogEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface AuditLogJpaRepository extends JpaRepository<AuditLogEntity, Long>, JpaSpecificationExecutor<AuditLogEntity> {
}
