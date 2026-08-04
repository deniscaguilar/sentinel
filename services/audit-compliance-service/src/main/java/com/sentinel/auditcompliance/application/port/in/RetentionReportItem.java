package com.sentinel.auditcompliance.application.port.in;

import java.time.Instant;

/**
 * RF04: relatório de retenção por tipo de recurso — o que existe (contagem e
 * item mais antigo), há quanto tempo, e quando será excluído. {@code lastRunAt}/
 * {@code lastRunRecordsPurged} refletem a última execução do job (RF03),
 * ambos {@code null} se o job nunca rodou para este {@code resourceType}.
 * {@code targetAvailable = false} indica uma política configurada para um
 * {@code resourceType} sem {@code RetentionTargetPort} registrado — a
 * política existe, mas o job de retenção ainda não consegue agir sobre ela.
 */
public record RetentionReportItem(
        String resourceType,
        int retentionDays,
        boolean targetAvailable,
        long activeCount,
        Instant oldestOccurredAt,
        Instant nextPurgeAt,
        Instant lastRunAt,
        Integer lastRunRecordsPurged) {
}
