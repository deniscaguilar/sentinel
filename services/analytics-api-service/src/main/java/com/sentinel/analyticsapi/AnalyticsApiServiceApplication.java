package com.sentinel.analyticsapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do analytics-api-service.
 *
 * Ver especificação em specs/08-analytics-api-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 *
 * UserDetailsServiceAutoConfiguration é excluída porque a autenticação é validada
 * localmente via chave pública do auth-service (JwtAuthenticationFilter) — sem ela,
 * o Spring Boot geraria um usuário/senha em memória não utilizado a cada startup.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
public class AnalyticsApiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalyticsApiServiceApplication.class, args);
    }
}
