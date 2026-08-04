package com.sentinel.devicefleet.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "heartbeats", schema = "device_fleet")
public class HeartbeatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gateway_id", nullable = false)
    private UUID gatewayId;

    @Column(name = "cpu_pct")
    private BigDecimal cpuPct;

    @Column(name = "gpu_pct")
    private BigDecimal gpuPct;

    @Column(name = "fps")
    private BigDecimal fps;

    @Column(name = "cameras_connected")
    private Integer camerasConnected;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected HeartbeatEntity() {
    }

    public HeartbeatEntity(
            Long id, UUID gatewayId, BigDecimal cpuPct, BigDecimal gpuPct, BigDecimal fps,
            Integer camerasConnected, Instant receivedAt) {
        this.id = id;
        this.gatewayId = gatewayId;
        this.cpuPct = cpuPct;
        this.gpuPct = gpuPct;
        this.fps = fps;
        this.camerasConnected = camerasConnected;
        this.receivedAt = receivedAt;
    }

    public Long getId() {
        return id;
    }

    public UUID getGatewayId() {
        return gatewayId;
    }

    public BigDecimal getCpuPct() {
        return cpuPct;
    }

    public BigDecimal getGpuPct() {
        return gpuPct;
    }

    public BigDecimal getFps() {
        return fps;
    }

    public Integer getCamerasConnected() {
        return camerasConnected;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
