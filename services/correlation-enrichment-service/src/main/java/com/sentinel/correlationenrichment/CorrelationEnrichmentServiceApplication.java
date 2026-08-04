package com.sentinel.correlationenrichment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do correlation-enrichment-service.
 *
 * Ver especificação em specs/06-correlation-enrichment-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class CorrelationEnrichmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CorrelationEnrichmentServiceApplication.class, args);
    }
}
