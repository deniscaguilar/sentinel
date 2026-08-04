package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Endereços dos serviços consultados por este agregador — RF01/RF02/RF04
 * (correlation-enrichment-service, RF06 daquele spec), RF01 (alerting-service,
 * RF04 daquele spec) e RF03 (media-service, RF03 daquele spec).
 */
@ConfigurationProperties(prefix = "sentinel.integration")
public record IntegrationProperties(Endpoint correlationEnrichment, Endpoint alerting, Endpoint media) {

    public record Endpoint(String baseUrl, Duration connectTimeout, Duration readTimeout) {
    }
}
