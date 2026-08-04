package com.sentinel.alerting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do alerting-service.
 *
 * Ver especificação em specs/07-alerting-service-spec.md e o padrão de arquitetura
 * (Clean Architecture) em specs/architecture-patterns.md.
 *
 * UserDetailsServiceAutoConfiguration é excluída porque a autenticação (RF04/RF05)
 * é validada localmente via chave pública do auth-service (JwtAuthenticationFilter)
 * — sem ela, o Spring Boot geraria um usuário/senha em memória não utilizado a cada
 * startup (mesmo ajuste feito nos demais serviços, ver specs/progress.md).
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
@ConfigurationPropertiesScan
public class AlertingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlertingServiceApplication.class, args);
    }
}
