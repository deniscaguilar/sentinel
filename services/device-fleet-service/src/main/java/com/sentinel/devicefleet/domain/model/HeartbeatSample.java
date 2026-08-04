package com.sentinel.devicefleet.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** RF02: uma amostra de telemetria periódica recebida de um gateway. */
public record HeartbeatSample(
        Long id,
        UUID gatewayId,
        BigDecimal cpuPct,
        BigDecimal gpuPct,
        BigDecimal fps,
        Integer camerasConnected,
        Instant receivedAt) {
}
