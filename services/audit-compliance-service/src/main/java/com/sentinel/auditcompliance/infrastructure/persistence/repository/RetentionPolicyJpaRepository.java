package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.infrastructure.persistence.entity.RetentionPolicyEntity;

import org.springframework.data.jpa.repository.JpaRepository;

interface RetentionPolicyJpaRepository extends JpaRepository<RetentionPolicyEntity, String> {
}
