package com.sentinel.devicefleet.infrastructure.persistence.entity;

import com.sentinel.devicefleet.domain.model.RolloutStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "model_rollouts", schema = "device_fleet")
public class ModelRolloutEntity {

    @Id
    private UUID id;

    @Column(name = "target_model_version", nullable = false)
    private String targetModelVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RolloutStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ModelRolloutEntity() {
    }

    public ModelRolloutEntity(UUID id, String targetModelVersion, RolloutStatus status, Instant createdAt) {
        this.id = id;
        this.targetModelVersion = targetModelVersion;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getTargetModelVersion() {
        return targetModelVersion;
    }

    public RolloutStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
