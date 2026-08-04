package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.infrastructure.persistence.entity.RetentionRunEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface RetentionRunJpaRepository extends JpaRepository<RetentionRunEntity, UUID> {

    Optional<RetentionRunEntity> findFirstByResourceTypeOrderByExecutedAtDesc(String resourceType);
}
