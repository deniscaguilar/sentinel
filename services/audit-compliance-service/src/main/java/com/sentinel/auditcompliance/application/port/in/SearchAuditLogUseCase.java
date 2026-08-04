package com.sentinel.auditcompliance.application.port.in;

import com.sentinel.auditcompliance.application.port.out.AuditLogFilter;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

/** RF02: consulta da trilha de auditoria, filtrável por usuário/ação/período. */
public interface SearchAuditLogUseCase {

    PagedResult<AuditLogEntry> search(AuditLogFilter filter, int page, int size);
}
