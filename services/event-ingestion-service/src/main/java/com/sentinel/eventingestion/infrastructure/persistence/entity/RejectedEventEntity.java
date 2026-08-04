package com.sentinel.eventingestion.infrastructure.persistence.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rejected_events", schema = "event_ingestion")
public class RejectedEventEntity {

    @Id
    private UUID id;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(nullable = false)
    private String reason;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected RejectedEventEntity() {
    }

    public RejectedEventEntity(UUID id, String payload, String reason, Instant receivedAt) {
        this.id = id;
        this.payload = payload;
        this.reason = reason;
        this.receivedAt = receivedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getPayload() {
        return payload;
    }

    public String getReason() {
        return reason;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
