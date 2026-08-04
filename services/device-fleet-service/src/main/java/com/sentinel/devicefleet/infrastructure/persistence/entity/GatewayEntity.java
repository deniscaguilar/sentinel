package com.sentinel.devicefleet.infrastructure.persistence.entity;

import com.sentinel.devicefleet.domain.model.GatewayStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gateways", schema = "device_fleet")
public class GatewayEntity {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "iot_thing_name", nullable = false)
    private String iotThingName;

    @Column(name = "iot_certificate_arn", nullable = false)
    private String iotCertificateArn;

    @Column(name = "model_version")
    private String modelVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GatewayStatus status;

    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;

    @Column(name = "offline_alerted_at")
    private Instant offlineAlertedAt;

    @Column(name = "provisioned_at", nullable = false)
    private Instant provisionedAt;

    protected GatewayEntity() {
    }

    public GatewayEntity(
            UUID id,
            UUID siteId,
            String iotThingName,
            String iotCertificateArn,
            String modelVersion,
            GatewayStatus status,
            Instant lastHeartbeatAt,
            Instant offlineAlertedAt,
            Instant provisionedAt) {
        this.id = id;
        this.siteId = siteId;
        this.iotThingName = iotThingName;
        this.iotCertificateArn = iotCertificateArn;
        this.modelVersion = modelVersion;
        this.status = status;
        this.lastHeartbeatAt = lastHeartbeatAt;
        this.offlineAlertedAt = offlineAlertedAt;
        this.provisionedAt = provisionedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public String getIotThingName() {
        return iotThingName;
    }

    public String getIotCertificateArn() {
        return iotCertificateArn;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public GatewayStatus getStatus() {
        return status;
    }

    public Instant getLastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    public Instant getOfflineAlertedAt() {
        return offlineAlertedAt;
    }

    public Instant getProvisionedAt() {
        return provisionedAt;
    }
}
