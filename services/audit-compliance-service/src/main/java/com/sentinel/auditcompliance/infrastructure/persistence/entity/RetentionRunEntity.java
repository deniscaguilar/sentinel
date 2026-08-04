package com.sentinel.auditcompliance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "retention_runs", schema = "audit")
public class RetentionRunEntity {

    @Id
    private UUID id;

    @Column(name = "executed_at", nullable = false)
    private Instant executedAt;

    @Column(name = "resource_type", nullable = false)
    private String resourceType;

    @Column(name = "records_purged", nullable = false)
    private int recordsPurged;

    protected RetentionRunEntity() {
    }

    public RetentionRunEntity(UUID id, Instant executedAt, String resourceType, int recordsPurged) {
        this.id = id;
        this.executedAt = executedAt;
        this.resourceType = resourceType;
        this.recordsPurged = recordsPurged;
    }

    public UUID getId() {
        return id;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public String getResourceType() {
        return resourceType;
    }

    public int getRecordsPurged() {
        return recordsPurged;
    }
}
