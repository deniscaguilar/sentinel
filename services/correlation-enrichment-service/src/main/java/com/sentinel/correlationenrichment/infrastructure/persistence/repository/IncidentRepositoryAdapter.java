package com.sentinel.correlationenrichment.infrastructure.persistence.repository;

import com.sentinel.correlationenrichment.application.port.out.IncidentFilter;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.Incident;
import com.sentinel.correlationenrichment.domain.model.IncidentStatus;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;
import com.sentinel.correlationenrichment.infrastructure.persistence.entity.IncidentEntity;
import com.sentinel.correlationenrichment.infrastructure.persistence.entity.IncidentEventEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
class IncidentRepositoryAdapter implements IncidentRepositoryPort {

    private final IncidentJpaRepository incidentJpaRepository;
    private final IncidentEventJpaRepository incidentEventJpaRepository;
    private final ObjectMapper objectMapper;

    IncidentRepositoryAdapter(
            IncidentJpaRepository incidentJpaRepository,
            IncidentEventJpaRepository incidentEventJpaRepository,
            ObjectMapper objectMapper) {
        this.incidentJpaRepository = incidentJpaRepository;
        this.incidentEventJpaRepository = incidentEventJpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public Incident correlate(ValidatedEvent event, RuleConfig rule) {
        incidentJpaRepository.acquireCorrelationLock(correlationLockKey(event.eventType(), event.siteId(), event.cameraId()));

        Optional<Incident> latestOpen = incidentJpaRepository
                .findFirstByIncidentTypeAndSiteIdAndCameraIdAndStatusOrderByLastEventAtDesc(
                        event.eventType(), event.siteId(), event.cameraId(), IncidentStatus.OPEN)
                .map(this::toDomain);

        Incident incident = latestOpen
                .filter(existing -> existing.isCorrelatable(event.detectedAt(), rule.dedupWindow()))
                .map(existing -> existing.correlate(event.detectedAt(), event.metadata()))
                .orElseGet(() -> Incident.open(
                        UUID.randomUUID(), event.eventType(), event.siteId(), event.cameraId(), event.detectedAt(), event.metadata()));

        Incident saved = save(incident);
        if (!incidentEventJpaRepository.existsByIncidentIdAndEventId(saved.id(), event.eventId())) {
            incidentEventJpaRepository.save(new IncidentEventEntity(UUID.randomUUID(), saved.id(), event.eventId()));
        }
        return saved;
    }

    private static long correlationLockKey(EventType type, UUID siteId, UUID cameraId) {
        return Objects.hash(type, siteId, cameraId);
    }

    @Override
    public Incident save(Incident incident) {
        return toDomain(incidentJpaRepository.save(toEntity(incident)));
    }

    @Override
    public Optional<Incident> findById(UUID id) {
        return incidentJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<UUID> findLinkedEventIds(UUID incidentId) {
        return incidentEventJpaRepository.findByIncidentId(incidentId).stream()
                .map(IncidentEventEntity::getEventId)
                .toList();
    }

    @Override
    public List<Incident> search(IncidentFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("lastEventAt").descending());
        return incidentJpaRepository.findAll(toSpecification(filter), pageRequest).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long count(IncidentFilter filter) {
        return incidentJpaRepository.count(toSpecification(filter));
    }

    @Override
    public int closeStale(EventType type, Instant cutoff) {
        return incidentJpaRepository.closeStale(type, cutoff);
    }

    private static Specification<IncidentEntity> toSpecification(IncidentFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.siteId() != null) {
                predicates.add(builder.equal(root.get("siteId"), filter.siteId()));
            }
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("lastEventAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("lastEventAt"), filter.to()));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private IncidentEntity toEntity(Incident incident) {
        return new IncidentEntity(
                incident.id(),
                incident.incidentType(),
                incident.siteId(),
                incident.cameraId(),
                incident.firstEventAt(),
                incident.lastEventAt(),
                incident.eventCount(),
                incident.status(),
                writeMetadata(incident.metadata()),
                incident.alertedAt());
    }

    private Incident toDomain(IncidentEntity entity) {
        return new Incident(
                entity.getId(),
                entity.getIncidentType(),
                entity.getSiteId(),
                entity.getCameraId(),
                entity.getFirstEventAt(),
                entity.getLastEventAt(),
                entity.getEventCount(),
                entity.getStatus(),
                readMetadata(entity.getMetadata()),
                entity.getAlertedAt());
    }

    private String writeMetadata(Map<String, Object> metadata) {
        return objectMapper.writeValueAsString(metadata != null ? metadata : Map.of());
    }

    private Map<String, Object> readMetadata(String json) {
        return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
        });
    }
}
