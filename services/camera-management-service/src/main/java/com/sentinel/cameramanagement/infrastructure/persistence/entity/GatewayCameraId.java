package com.sentinel.cameramanagement.infrastructure.persistence.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class GatewayCameraId implements Serializable {

    private UUID gatewayId;
    private UUID cameraId;

    public GatewayCameraId() {
    }

    public GatewayCameraId(UUID gatewayId, UUID cameraId) {
        this.gatewayId = gatewayId;
        this.cameraId = cameraId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GatewayCameraId other)) {
            return false;
        }
        return Objects.equals(gatewayId, other.gatewayId) && Objects.equals(cameraId, other.cameraId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(gatewayId, cameraId);
    }
}
