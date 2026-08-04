package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;
import com.sentinel.auditcompliance.infrastructure.persistence.entity.RetentionPolicyEntity;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
class RetentionPolicyRepositoryAdapter implements RetentionPolicyRepositoryPort {

    private final RetentionPolicyJpaRepository jpaRepository;

    RetentionPolicyRepositoryAdapter(RetentionPolicyJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<RetentionPolicy> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public RetentionPolicy save(RetentionPolicy policy) {
        RetentionPolicyEntity entity = jpaRepository.findById(policy.resourceType())
                .map(existing -> {
                    existing.setRetentionDays(policy.retentionDays());
                    return existing;
                })
                .orElseGet(() -> new RetentionPolicyEntity(policy.resourceType(), policy.retentionDays()));
        return toDomain(jpaRepository.save(entity));
    }

    private RetentionPolicy toDomain(RetentionPolicyEntity entity) {
        return new RetentionPolicy(entity.getResourceType(), entity.getRetentionDays());
    }
}
