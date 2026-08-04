package com.sentinel.auditcompliance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * RNF02: registro de uma execução do job de retenção para um {@code resourceType}
 * — o que foi excluído (contagem) e quando. Junto com o {@link AuditLogEntry}
 * gerado para a mesma execução (ação {@code retention.purge_executed}), é o que
 * torna o job auditável.
 */
public record RetentionRun(UUID id, Instant executedAt, String resourceType, int recordsPurged) {

    public static RetentionRun of(UUID id, Instant executedAt, String resourceType, int recordsPurged) {
        return new RetentionRun(id, executedAt, resourceType, recordsPurged);
    }
}
