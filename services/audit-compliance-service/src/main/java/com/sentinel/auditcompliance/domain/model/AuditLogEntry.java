package com.sentinel.auditcompliance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * RF01: um registro append-only da trilha de auditoria — login, alteração de
 * cadastro, exclusão de mídia, mudança de regra de alerta, execução do job de
 * retenção (RNF02), entre outras ações sensíveis emitidas pelos demais
 * serviços. RNF01: não existe operação de update/delete em nenhuma camada
 * deste serviço para esta entidade — uma vez gravado, um {@code AuditLogEntry}
 * é imutável. {@code actorUserId} é {@code null} para ações disparadas pelo
 * próprio sistema (ex.: job de retenção). {@code details} é o JSON bruto de
 * metadata específico da ação, repassado como veio do produtor (mesmo
 * tratamento de {@code RawEvent.metadata} no event-ingestion-service).
 */
public record AuditLogEntry(
        Long id,
        UUID actorUserId,
        String action,
        String resourceType,
        String resourceId,
        String details,
        Instant occurredAt) {

    public AuditLogEntry {
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action é obrigatório");
        }
        if (resourceType == null || resourceType.isBlank()) {
            throw new IllegalArgumentException("resourceType é obrigatório");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("occurredAt é obrigatório");
        }
    }

    public static AuditLogEntry newEntry(
            UUID actorUserId, String action, String resourceType, String resourceId, String details, Instant occurredAt) {
        return new AuditLogEntry(null, actorUserId, action, resourceType, resourceId, details, occurredAt);
    }
}
