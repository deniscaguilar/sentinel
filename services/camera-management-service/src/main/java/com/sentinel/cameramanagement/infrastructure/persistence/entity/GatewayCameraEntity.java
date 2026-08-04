package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "gateway_cameras", schema = "camera_mgmt")
@IdClass(GatewayCameraId.class)
public class GatewayCameraEntity {

    @Id
    @Column(name = "gateway_id")
    private UUID gatewayId;

    @Id
    @Column(name = "camera_id")
    private UUID cameraId;

    protected GatewayCameraEntity() {
    }

    public GatewayCameraEntity(UUID gatewayId, UUID cameraId) {
        this.gatewayId = gatewayId;
        this.cameraId = cameraId;
    }

    public UUID getGatewayId() {
        return gatewayId;
    }

    public UUID getCameraId() {
        return cameraId;
    }
}
