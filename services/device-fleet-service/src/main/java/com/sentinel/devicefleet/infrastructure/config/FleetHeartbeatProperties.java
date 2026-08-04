package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** RF03 (delayedAfter, "> 5 min sem heartbeat = suspeito") e RF05 (offlineAfter, limiar configurável). */
@ConfigurationProperties(prefix = "sentinel.fleet.heartbeat")
public record FleetHeartbeatProperties(Duration delayedAfter, Duration offlineAfter, Duration reconcileInterval) {
}
