package com.sentinel.alerting.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Alertas referem-se a incidentes sobre pessoas (mesma razão de negócio do
 * media-service/correlation-enrichment-service para exigir autenticação em
 * toda a API). Leitura (RF04, GET /api/v1/alerts; GET /api/v1/notification-rules):
 * qualquer role autenticada. Reconhecimento (RF05, PATCH .../acknowledge) e
 * cadastro de regra (RF02, POST /api/v1/notification-rules): ADMIN/OPERADOR,
 * mesmo critério de "escrita" usado nos demais serviços.
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info"
    };

    private static final String[] WRITE_ROLES = {"ADMIN", "OPERADOR"};
    private static final String[] READ_ROLES = {"ADMIN", "OPERADOR", "VISUALIZADOR"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtClaimsValidator jwtClaimsValidator)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/alerts/**").hasAnyRole(READ_ROLES)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/alerts/**").hasAnyRole(WRITE_ROLES)
                        .requestMatchers(HttpMethod.GET, "/api/v1/notification-rules").hasAnyRole(READ_ROLES)
                        .requestMatchers(HttpMethod.POST, "/api/v1/notification-rules").hasAnyRole(WRITE_ROLES)
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtClaimsValidator),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
