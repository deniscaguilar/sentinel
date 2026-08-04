package com.sentinel.eventingestion.infrastructure.persistence.repository;

import com.sentinel.eventingestion.application.port.out.RawEventFilter;
import com.sentinel.eventingestion.application.port.out.RawEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.RawEvent;
import com.sentinel.eventingestion.infrastructure.persistence.entity.RawEventEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
class RawEventRepositoryAdapter implements RawEventRepositoryPort {

    private final RawEventJpaRepository jpaRepository;

    RawEventRepositoryAdapter(RawEventJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public RawEvent save(RawEvent event) {
        if (jpaRepository.existsById(event.id())) {
            return jpaRepository.findById(event.id()).map(RawEventRepositoryAdapter::toDomain).orElseThrow();
        }
        return toDomain(jpaRepository.save(toEntity(event)));
    }

    @Override
    public List<RawEvent> search(RawEventFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("receivedAt").descending());
        return jpaRepository.findAll(toSpecification(filter), pageRequest).stream()
                .map(RawEventRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long count(RawEventFilter filter) {
        return jpaRepository.count(toSpecification(filter));
    }

    private static Specification<RawEventEntity> toSpecification(RawEventFilter filter) {
        return (root, query, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (filter.siteId() != null) {
                predicates.add(builder.equal(root.get("siteId"), filter.siteId()));
            }
            if (filter.cameraId() != null) {
                predicates.add(builder.equal(root.get("cameraId"), filter.cameraId()));
            }
            if (filter.eventType() != null) {
                predicates.add(builder.equal(root.get("eventType"), filter.eventType()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("receivedAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("receivedAt"), filter.to()));
            }
            return builder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private static RawEventEntity toEntity(RawEvent event) {
        return new RawEventEntity(
                event.id(),
                event.eventType(),
                event.siteId(),
                event.cameraId(),
                event.gatewayId(),
                event.detectedAt(),
                event.receivedAt(),
                event.confidence(),
                event.metadata(),
                event.mediaRef(),
                event.schemaVersion());
    }

    private static RawEvent toDomain(RawEventEntity entity) {
        return new RawEvent(
                entity.getId(),
                entity.getEventType(),
                entity.getSiteId(),
                entity.getCameraId(),
                entity.getGatewayId(),
                entity.getDetectedAt(),
                entity.getReceivedAt(),
                entity.getConfidence(),
                entity.getMetadata(),
                entity.getMediaRef(),
                entity.getSchemaVersion());
    }
}
