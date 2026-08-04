package com.sentinel.auditcompliance.infrastructure.web.dto;

import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

import java.time.Instant;
import java.util.UUID;

public record AuditLogEntryResponse(
        Long id,
        UUID actorUserId,
        String action,
        String resourceType,
        String resourceId,
        String details,
        Instant occurredAt) {

    public static AuditLogEntryResponse from(AuditLogEntry entry) {
        return new AuditLogEntryResponse(
                entry.id(), entry.actorUserId(), entry.action(), entry.resourceType(), entry.resourceId(),
                entry.details(), entry.occurredAt());
    }
}
