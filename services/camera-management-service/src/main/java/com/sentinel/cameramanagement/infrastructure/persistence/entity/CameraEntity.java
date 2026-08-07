package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import com.sentinel.cameramanagement.domain.model.CameraStatus;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cameras", schema = "camera_mgmt")
public class CameraEntity {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(nullable = false)
    private String model;

    @Column(name = "rtsp_url", nullable = false)
    private String rtspUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CameraStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String zones;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    protected CameraEntity() {
    }

    public CameraEntity(
            UUID id,
            UUID siteId,
            String model,
            String rtspUrl,
            CameraStatus status,
            String zones,
            Instant createdAt,
            UUID tenantId) {
        this.id = id;
        this.siteId = siteId;
        this.model = model;
        this.rtspUrl = rtspUrl;
        this.status = status;
        this.zones = zones;
        this.createdAt = createdAt;
        this.tenantId = tenantId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public String getModel() {
        return model;
    }

    public String getRtspUrl() {
        return rtspUrl;
    }

    public CameraStatus getStatus() {
        return status;
    }

    public String getZones() {
        return zones;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getTenantId() {
        return tenantId;
    }
}
