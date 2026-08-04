package com.sentinel.correlationenrichment.infrastructure.persistence.repository;

import com.sentinel.correlationenrichment.infrastructure.persistence.entity.RuleConfigEntity;

import org.springframework.data.jpa.repository.JpaRepository;

interface RuleConfigJpaRepository extends JpaRepository<RuleConfigEntity, String> {
}
