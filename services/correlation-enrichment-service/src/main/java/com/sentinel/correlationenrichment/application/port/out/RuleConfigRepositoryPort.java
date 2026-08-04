package com.sentinel.correlationenrichment.application.port.out;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

import java.util.List;
import java.util.Optional;

public interface RuleConfigRepositoryPort {

    Optional<RuleConfig> findByEventType(EventType eventType);

    RuleConfig save(RuleConfig ruleConfig);

    /** Usado pelo fechamento periódico de incidentes obsoletos (RF03), que precisa da janela de dedup de cada tipo. */
    List<RuleConfig> findAll();
}
