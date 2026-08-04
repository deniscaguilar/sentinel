package com.sentinel.devicefleet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do device-fleet-service.
 *
 * Ver especificação em specs/03-device-fleet-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 *
 * UserDetailsServiceAutoConfiguration é excluída porque a autenticação é validada
 * localmente via chave pública do auth-service (JwtAuthenticationFilter) — sem ela, o
 * Spring Boot geraria um usuário/senha em memória não utilizado a cada startup (mesmo
 * ajuste feito nos demais serviços). @EnableScheduling habilita o
 * AuthServicePublicKeyProvider (retry) e o FleetReconciliationScheduler (RF03/RF05).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
public class DeviceFleetServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeviceFleetServiceApplication.class, args);
    }
}
