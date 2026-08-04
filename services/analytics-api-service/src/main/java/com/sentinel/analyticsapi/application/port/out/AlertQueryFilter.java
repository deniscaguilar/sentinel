package com.sentinel.analyticsapi.application.port.out;

import java.time.Instant;
import java.util.UUID;

public record AlertQueryFilter(UUID siteId, String status, Instant from, Instant to) {
}
