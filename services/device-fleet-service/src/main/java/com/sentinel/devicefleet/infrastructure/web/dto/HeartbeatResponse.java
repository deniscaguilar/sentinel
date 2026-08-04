package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.domain.model.HeartbeatSample;

import java.math.BigDecimal;
import java.time.Instant;

public record HeartbeatResponse(
        BigDecimal cpuPct, BigDecimal gpuPct, BigDecimal fps, Integer camerasConnected, Instant receivedAt) {

    public static HeartbeatResponse from(HeartbeatSample sample) {
        return new HeartbeatResponse(
                sample.cpuPct(), sample.gpuPct(), sample.fps(), sample.camerasConnected(), sample.receivedAt());
    }
}
