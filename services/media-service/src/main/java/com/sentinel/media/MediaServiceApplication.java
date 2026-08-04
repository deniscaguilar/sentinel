package com.sentinel.media;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do media-service.
 *
 * Ver especificação em specs/05-media-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class MediaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MediaServiceApplication.class, args);
    }
}
