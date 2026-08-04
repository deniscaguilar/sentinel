package com.sentinel.devicefleet.infrastructure.persistence.entity;

import com.sentinel.devicefleet.domain.model.RolloutTargetStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rollout_targets", schema = "device_fleet")
public class RolloutTargetEntity {

    @Id
    private UUID id;

    @Column(name = "rollout_id", nullable = false)
    private UUID rolloutId;

    @Column(name = "gateway_id", nullable = false)
    private UUID gatewayId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RolloutTargetStatus status;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "failure_reason")
    private String failureReason;

    protected RolloutTargetEntity() {
    }

    public RolloutTargetEntity(
            UUID id, UUID rolloutId, UUID gatewayId, RolloutTargetStatus status,
            Instant sentAt, Instant confirmedAt, String failureReason) {
        this.id = id;
        this.rolloutId = rolloutId;
        this.gatewayId = gatewayId;
        this.status = status;
        this.sentAt = sentAt;
        this.confirmedAt = confirmedAt;
        this.failureReason = failureReason;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRolloutId() {
        return rolloutId;
    }

    public UUID getGatewayId() {
        return gatewayId;
    }

    public RolloutTargetStatus getStatus() {
        return status;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
