package com.sentinel.auditcompliance.domain.model;

import com.sentinel.auditcompliance.domain.exception.InvalidRetentionPolicyException;

/**
 * RF03: prazo de retenção configurável por tipo de recurso. {@code resourceType}
 * identifica o alvo de retenção acionado pelo job periódico — ex.: {@code media},
 * {@code raw_event} (ver {@code RetentionTargetPort#resourceType()}).
 */
public record RetentionPolicy(String resourceType, int retentionDays) {

    public RetentionPolicy {
        if (resourceType == null || resourceType.isBlank()) {
            throw new InvalidRetentionPolicyException("resourceType é obrigatório");
        }
        if (retentionDays <= 0) {
            throw new InvalidRetentionPolicyException("retentionDays deve ser positivo, recebido: " + retentionDays);
        }
    }
}
