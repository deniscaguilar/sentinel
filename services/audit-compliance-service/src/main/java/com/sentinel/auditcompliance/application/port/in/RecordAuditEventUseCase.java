package com.sentinel.auditcompliance.application.port.in;

import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

/**
 * RF01: registra um evento de auditoria recebido de outro serviço (login,
 * alteração de cadastro, exclusão de mídia, mudança de regra de alerta) ou
 * gerado internamente pelo job de retenção (RNF02). Append-only — não há
 * caso de uso de edição/remoção (RNF01).
 */
public interface RecordAuditEventUseCase {

    AuditLogEntry record(AuditLogEntry entry);
}
