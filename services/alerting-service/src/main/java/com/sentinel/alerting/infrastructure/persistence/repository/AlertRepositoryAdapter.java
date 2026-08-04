package com.sentinel.alerting.infrastructure.persistence.repository;

import com.sentinel.alerting.application.port.out.AlertFilter;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.domain.model.Alert;
import com.sentinel.alerting.infrastructure.persistence.entity.AlertEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class AlertRepositoryAdapter implements AlertRepositoryPort {

    private final AlertJpaRepository jpaRepository;

    AlertRepositoryAdapter(AlertJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Alert save(Alert alert) {
        return toDomain(jpaRepository.save(toEntity(alert)));
    }

    @Override
    public Optional<Alert> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Alert> search(AlertFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("sentAt").descending());
        return jpaRepository.findAll(toSpecification(filter), pageRequest).stream().map(this::toDomain).toList();
    }

    @Override
    public long count(AlertFilter filter) {
        return jpaRepository.count(toSpecification(filter));
    }

    private static Specification<AlertEntity> toSpecification(AlertFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.siteId() != null) {
                predicates.add(builder.equal(root.get("siteId"), filter.siteId()));
            }
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("sentAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("sentAt"), filter.to()));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AlertEntity toEntity(Alert alert) {
        return new AlertEntity(
                alert.id(), alert.incidentId(), alert.siteId(), alert.channel(), alert.recipient(), alert.status(),
                alert.sentAt(), alert.acknowledgedAt(), alert.acknowledgedBy());
    }

    private Alert toDomain(AlertEntity entity) {
        return new Alert(
                entity.getId(), entity.getIncidentId(), entity.getSiteId(), entity.getChannel(), entity.getRecipient(),
                entity.getStatus(), entity.getSentAt(), entity.getAcknowledgedAt(), entity.getAcknowledgedBy());
    }
}
