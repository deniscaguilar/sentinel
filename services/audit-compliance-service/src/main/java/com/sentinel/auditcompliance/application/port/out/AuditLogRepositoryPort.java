package com.sentinel.auditcompliance.application.port.out;

import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

import java.util.List;

/** RNF01: {@code save} é a única operação de escrita — não há update nem delete. */
public interface AuditLogRepositoryPort {

    AuditLogEntry save(AuditLogEntry entry);

    List<AuditLogEntry> search(AuditLogFilter filter, int page, int size);

    long count(AuditLogFilter filter);
}
