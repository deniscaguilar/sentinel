package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import com.sentinel.cameramanagement.domain.model.SiteStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sites", schema = "camera_mgmt")
public class SiteEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SiteStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    protected SiteEntity() {
    }

    public SiteEntity(UUID id, String name, String address, SiteStatus status, Instant createdAt, UUID tenantId) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
        this.tenantId = tenantId;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public SiteStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getTenantId() {
        return tenantId;
    }
}
