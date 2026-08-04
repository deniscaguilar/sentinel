package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF01/RF02/RF04: os endpoints do correlation-enrichment-service consultados
 * por este serviço são paginados — {@code incidentsPageSize} controla o
 * tamanho de cada página buscada e {@code maxPagesPerQuery} é uma salvaguarda
 * para não paginar indefinidamente se o período pedido for muito amplo.
 */
@ConfigurationProperties(prefix = "sentinel.analytics")
public record AnalyticsProperties(int incidentsPageSize, int maxPagesPerQuery) {
}
