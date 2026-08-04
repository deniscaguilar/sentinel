package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import com.sentinel.cameramanagement.domain.model.CameraStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "camera_status_history", schema = "camera_mgmt")
public class CameraStatusHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "camera_id", nullable = false)
    private UUID cameraId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status")
    private CameraStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false)
    private CameraStatus newStatus;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected CameraStatusHistoryEntity() {
    }

    public CameraStatusHistoryEntity(
            UUID id, UUID cameraId, CameraStatus previousStatus, CameraStatus newStatus, Instant changedAt) {
        this.id = id;
        this.cameraId = cameraId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedAt = changedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCameraId() {
        return cameraId;
    }

    public CameraStatus getPreviousStatus() {
        return previousStatus;
    }

    public CameraStatus getNewStatus() {
        return newStatus;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
