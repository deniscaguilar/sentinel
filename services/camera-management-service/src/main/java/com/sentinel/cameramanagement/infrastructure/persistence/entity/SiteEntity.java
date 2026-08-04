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

    protected SiteEntity() {
    }

    public SiteEntity(UUID id, String name, String address, SiteStatus status, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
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
}
