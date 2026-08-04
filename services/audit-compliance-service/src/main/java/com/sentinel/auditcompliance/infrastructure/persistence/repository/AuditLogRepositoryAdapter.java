package com.sentinel.auditcompliance.infrastructure.persistence.repository;

import com.sentinel.auditcompliance.application.port.out.AuditLogFilter;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;
import com.sentinel.auditcompliance.infrastructure.persistence.entity.AuditLogEntity;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** RNF01: nunca expõe update/delete — apenas {@code save} (insert) e consultas. */
@Component
class AuditLogRepositoryAdapter implements AuditLogRepositoryPort {

    private final AuditLogJpaRepository jpaRepository;

    AuditLogRepositoryAdapter(AuditLogJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public AuditLogEntry save(AuditLogEntry entry) {
        return toDomain(jpaRepository.save(toEntity(entry)));
    }

    @Override
    public List<AuditLogEntry> search(AuditLogFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("occurredAt").descending());
        return jpaRepository.findAll(toSpecification(filter), pageRequest).stream().map(this::toDomain).toList();
    }

    @Override
    public long count(AuditLogFilter filter) {
        return jpaRepository.count(toSpecification(filter));
    }

    private static Specification<AuditLogEntity> toSpecification(AuditLogFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.actorUserId() != null) {
                predicates.add(builder.equal(root.get("actorUserId"), filter.actorUserId()));
            }
            if (filter.action() != null) {
                predicates.add(builder.equal(root.get("action"), filter.action()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("occurredAt"), filter.to()));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AuditLogEntity toEntity(AuditLogEntry entry) {
        return new AuditLogEntity(
                entry.id(), entry.actorUserId(), entry.action(), entry.resourceType(), entry.resourceId(),
                entry.details(), entry.occurredAt());
    }

    private AuditLogEntry toDomain(AuditLogEntity entity) {
        return new AuditLogEntry(
                entity.getId(), entity.getActorUserId(), entity.getAction(), entity.getResourceType(),
                entity.getResourceId(), entity.getDetails(), entity.getOccurredAt());
    }
}
