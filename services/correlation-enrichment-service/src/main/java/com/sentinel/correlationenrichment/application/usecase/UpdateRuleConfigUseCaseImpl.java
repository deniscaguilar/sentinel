package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.in.RuleConfigUpdate;
import com.sentinel.correlationenrichment.application.port.in.UpdateRuleConfigUseCase;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

public class UpdateRuleConfigUseCaseImpl implements UpdateRuleConfigUseCase {

    private final RuleConfigRepositoryPort ruleConfigRepository;

    public UpdateRuleConfigUseCaseImpl(RuleConfigRepositoryPort ruleConfigRepository) {
        this.ruleConfigRepository = ruleConfigRepository;
    }

    @Override
    public RuleConfig update(EventType eventType, RuleConfigUpdate command) {
        RuleConfig ruleConfig = new RuleConfig(
                eventType, command.dedupWindow(), command.minEventCount(), command.metadataField(), command.metadataMinValue());
        return ruleConfigRepository.save(ruleConfig);
    }
}
