package com.sentinel.eventingestion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do event-ingestion-service.
 *
 * Ver especificação em specs/04-event-ingestion-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 *
 * UserDetailsServiceAutoConfiguration é excluída porque a autenticação (RF06) é
 * validada localmente via chave pública do auth-service (JwtAuthenticationFilter)
 * — sem ela, o Spring Boot geraria um usuário/senha em memória não utilizado a
 * cada startup (mesmo ajuste feito no auth-service e no camera-management-service).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
public class EventIngestionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventIngestionServiceApplication.class, args);
    }
}
