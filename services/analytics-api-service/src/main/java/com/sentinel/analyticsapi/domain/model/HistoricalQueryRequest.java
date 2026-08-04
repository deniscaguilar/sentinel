package com.sentinel.analyticsapi.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * RF05: parâmetros de uma consulta sobre dados históricos de eventos (além do
 * período retido em RDS), resolvida de forma assíncrona via Athena sobre S3.
 */
public record HistoricalQueryRequest(UUID siteId, Instant from, Instant to) {
}
