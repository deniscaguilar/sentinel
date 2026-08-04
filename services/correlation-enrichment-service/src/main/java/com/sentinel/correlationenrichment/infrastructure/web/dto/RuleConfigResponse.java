package com.sentinel.correlationenrichment.infrastructure.web.dto;

import com.sentinel.correlationenrichment.domain.model.RuleConfig;

public record RuleConfigResponse(
        String eventType, long dedupWindowSeconds, int minEventCount, String metadataField, Double metadataMinValue) {

    public static RuleConfigResponse from(RuleConfig ruleConfig) {
        return new RuleConfigResponse(
                ruleConfig.eventType().wireValue(),
                ruleConfig.dedupWindow().toSeconds(),
                ruleConfig.minEventCount(),
                ruleConfig.metadataField(),
                ruleConfig.metadataMinValue());
    }
}
