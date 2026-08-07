package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.ListRuleConfigsUseCase;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

import java.util.Arrays;
import java.util.List;

public class ListRuleConfigsUseCaseImpl implements ListRuleConfigsUseCase {

    private final RuleConfigRepositoryPort ruleConfigRepository;

    public ListRuleConfigsUseCaseImpl(RuleConfigRepositoryPort ruleConfigRepository) {
        this.ruleConfigRepository = ruleConfigRepository;
    }

    @Override
    public List<RuleConfig> listAll() {
        return Arrays.stream(EventType.values())
                .map(eventType -> ruleConfigRepository.findByEventType(eventType)
                        .orElseGet(() -> RuleConfig.defaults(eventType)))
                .toList();
    }
}
