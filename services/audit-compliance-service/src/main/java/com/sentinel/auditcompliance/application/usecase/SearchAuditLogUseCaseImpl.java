package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.PagedResult;
import com.sentinel.auditcompliance.application.port.in.SearchAuditLogUseCase;
import com.sentinel.auditcompliance.application.port.out.AuditLogFilter;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

public class SearchAuditLogUseCaseImpl implements SearchAuditLogUseCase {

    private final AuditLogRepositoryPort auditLogRepository;

    public SearchAuditLogUseCaseImpl(AuditLogRepositoryPort auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public PagedResult<AuditLogEntry> search(AuditLogFilter filter, int page, int size) {
        return new PagedResult<>(
                auditLogRepository.search(filter, page, size), page, size, auditLogRepository.count(filter));
    }
}
