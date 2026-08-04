package com.sentinel.correlationenrichment.infrastructure.persistence.repository;

import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.infrastructure.persistence.entity.RuleConfigEntity;

import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Component
class RuleConfigRepositoryAdapter implements RuleConfigRepositoryPort {

    private final RuleConfigJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    RuleConfigRepositoryAdapter(RuleConfigJpaRepository jpaRepository, ObjectMapper objectMapper) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<RuleConfig> findByEventType(EventType eventType) {
        return jpaRepository.findById(eventType.wireValue()).map(this::toDomain);
    }

    @Override
    public RuleConfig save(RuleConfig ruleConfig) {
        return toDomain(jpaRepository.save(toEntity(ruleConfig)));
    }

    @Override
    public List<RuleConfig> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    private RuleConfigEntity toEntity(RuleConfig ruleConfig) {
        AlertThreshold threshold =
                new AlertThreshold(ruleConfig.minEventCount(), ruleConfig.metadataField(), ruleConfig.metadataMinValue());
        return new RuleConfigEntity(
                ruleConfig.eventType().wireValue(),
                (int) ruleConfig.dedupWindow().toSeconds(),
                objectMapper.writeValueAsString(threshold));
    }

    private RuleConfig toDomain(RuleConfigEntity entity) {
        EventType eventType = EventType.fromWireValue(entity.getEventType())
                .orElseThrow(() -> new IllegalStateException("event_type desconhecido em rule_configs: " + entity.getEventType()));
        AlertThreshold threshold = objectMapper.readValue(entity.getAlertThreshold(), AlertThreshold.class);
        return new RuleConfig(
                eventType,
                Duration.ofSeconds(entity.getDedupWindowSeconds()),
                threshold.minEventCount() != null ? threshold.minEventCount() : 1,
                threshold.metadataField(),
                threshold.metadataMinValue());
    }

    private record AlertThreshold(Integer minEventCount, String metadataField, Double metadataMinValue) {
    }
}
