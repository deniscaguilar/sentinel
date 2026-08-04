package com.sentinel.auditcompliance.application.port.in;

import java.util.List;

/**
 * RF03: aplica a política de retenção configurada — aciona a exclusão em cada
 * alvo registrado ({@code RetentionTargetPort}, ex.: media-service,
 * event-ingestion-service) e persiste o resultado (RNF02). Disparado
 * periodicamente pelo {@code RetentionScheduler}.
 */
public interface ApplyRetentionPolicyUseCase {

    List<RetentionRunResult> apply();

    record RetentionRunResult(String resourceType, int recordsPurged) {
    }
}
