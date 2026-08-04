package com.sentinel.eventingestion.infrastructure.persistence.repository;

import com.sentinel.eventingestion.application.port.out.RejectedEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.RejectedEvent;
import com.sentinel.eventingestion.infrastructure.persistence.entity.RejectedEventEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

import java.util.List;

/**
 * {@code rejected_events.payload} é {@code jsonb} (specs/04-event-ingestion-service-spec.md)
 * — payloads que não são JSON válido (ex.: mensagem corrompida no transporte)
 * são reencodados como uma string JSON para não violar a coluna.
 */
@Component
class RejectedEventRepositoryAdapter implements RejectedEventRepositoryPort {

    private final RejectedEventJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    RejectedEventRepositoryAdapter(RejectedEventJpaRepository jpaRepository, ObjectMapper objectMapper) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public RejectedEvent save(RejectedEvent rejectedEvent) {
        RejectedEventEntity saved = jpaRepository.save(new RejectedEventEntity(
                rejectedEvent.id(), asJsonbValue(rejectedEvent.payload()), rejectedEvent.reason(),
                rejectedEvent.receivedAt()));
        return toDomain(saved);
    }

    @Override
    public List<RejectedEvent> findRecent(int page, int size) {
        return jpaRepository.findAllByOrderByReceivedAtDesc(PageRequest.of(page, size)).stream()
                .map(RejectedEventRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    private String asJsonbValue(String payload) {
        try {
            objectMapper.readTree(payload);
            return payload;
        } catch (RuntimeException e) {
            return objectMapper.writeValueAsString(payload);
        }
    }

    private static RejectedEvent toDomain(RejectedEventEntity entity) {
        return new RejectedEvent(entity.getId(), entity.getPayload(), entity.getReason(), entity.getReceivedAt());
    }
}
