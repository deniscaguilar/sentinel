package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.domain.model.RetentionRun;
import com.sentinel.auditcompliance.infrastructure.persistence.entity.RetentionRunEntity;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class RetentionRunRepositoryAdapter implements RetentionRunRepositoryPort {

    private final RetentionRunJpaRepository jpaRepository;

    RetentionRunRepositoryAdapter(RetentionRunJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public RetentionRun save(RetentionRun run) {
        return toDomain(jpaRepository.save(toEntity(run)));
    }

    @Override
    public Optional<RetentionRun> findLatestByResourceType(String resourceType) {
        return jpaRepository.findFirstByResourceTypeOrderByExecutedAtDesc(resourceType).map(this::toDomain);
    }

    private RetentionRunEntity toEntity(RetentionRun run) {
        return new RetentionRunEntity(run.id(), run.executedAt(), run.resourceType(), run.recordsPurged());
    }

    private RetentionRun toDomain(RetentionRunEntity entity) {
        return RetentionRun.of(entity.getId(), entity.getExecutedAt(), entity.getResourceType(), entity.getRecordsPurged());
    }
}
