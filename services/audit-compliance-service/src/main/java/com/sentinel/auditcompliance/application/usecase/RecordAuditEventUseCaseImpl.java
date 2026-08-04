package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.RecordAuditEventUseCase;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

public class RecordAuditEventUseCaseImpl implements RecordAuditEventUseCase {

    private final AuditLogRepositoryPort auditLogRepository;

    public RecordAuditEventUseCaseImpl(AuditLogRepositoryPort auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public AuditLogEntry record(AuditLogEntry entry) {
        return auditLogRepository.save(entry);
    }
}
