package com.sentinel.devicefleet.domain.model;

import java.time.Duration;

/** RF03: os três estados de saúde expostos no status agregado da frota. */
public enum GatewayStatus {
    ONLINE,
    DELAYED,
    OFFLINE;

    /**
     * RF03 ({@code > 5 min sem heartbeat = suspeito}) e RF05 (limiar configurável de
     * offline). {@code delayedAfter} e {@code offlineAfter} são configuráveis
     * (sentinel.fleet.heartbeat.*), não fixos em código.
     */
    public static GatewayStatus fromElapsed(Duration elapsedSinceLastSignal, Duration delayedAfter, Duration offlineAfter) {
        if (elapsedSinceLastSignal.compareTo(delayedAfter) < 0) {
            return ONLINE;
        }
        if (elapsedSinceLastSignal.compareTo(offlineAfter) < 0) {
            return DELAYED;
        }
        return OFFLINE;
    }
}
