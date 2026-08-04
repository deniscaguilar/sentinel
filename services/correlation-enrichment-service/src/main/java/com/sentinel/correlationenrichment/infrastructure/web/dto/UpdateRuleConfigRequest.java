package com.sentinel.correlationenrichment.infrastructure.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** RF04/RNF01: corpo de {@code PATCH /api/v1/rules/{event_type}} — substitui a regra inteira, sem merge parcial. */
public record UpdateRuleConfigRequest(
        @NotNull @Min(1) Long dedupWindowSeconds,
        @NotNull @Min(1) Integer minEventCount,
        String metadataField,
        Double metadataMinValue) {
}
