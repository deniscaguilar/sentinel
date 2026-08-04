package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gateways", schema = "camera_mgmt")
public class GatewayEntity {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "model_version", nullable = false)
    private String modelVersion;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    protected GatewayEntity() {
    }

    public GatewayEntity(UUID id, UUID siteId, String modelVersion, Instant lastSeenAt) {
        this.id = id;
        this.siteId = siteId;
        this.modelVersion = modelVersion;
        this.lastSeenAt = lastSeenAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }
}
