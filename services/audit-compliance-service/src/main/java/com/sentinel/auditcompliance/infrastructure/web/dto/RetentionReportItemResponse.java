package com.sentinel.auditcompliance.infrastructure.web.dto;

import com.sentinel.auditcompliance.application.port.in.RetentionReportItem;

import java.time.Instant;

public record RetentionReportItemResponse(
        String resourceType,
        int retentionDays,
        boolean targetAvailable,
        long activeCount,
        Instant oldestOccurredAt,
        Instant nextPurgeAt,
        Instant lastRunAt,
        Integer lastRunRecordsPurged) {

    public static RetentionReportItemResponse from(RetentionReportItem item) {
        return new RetentionReportItemResponse(
                item.resourceType(), item.retentionDays(), item.targetAvailable(), item.activeCount(),
                item.oldestOccurredAt(), item.nextPurgeAt(), item.lastRunAt(), item.lastRunRecordsPurged());
    }
}
