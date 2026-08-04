package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Escritas (RF01 provisionamento, RF04 disparo de rollout) exigem ADMIN/OPERADOR —
 * mesmo critério de "escrita" já usado nos demais serviços. Leituras (RF03 status/
 * telemetria, RF04 consulta de rollout) exigem apenas um JWT válido, qualquer role —
 * dados operacionais de saúde da frota, não dado pessoal (diferente de
 * media-service/correlation-enrichment-service, que restringem leitura por conterem
 * dados sobre pessoas).
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info"
    };

    private static final String[] WRITE_ENDPOINTS = {
            "/api/v1/fleet/gateways/*/provision",
            "/api/v1/fleet/rollouts"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtClaimsValidator jwtClaimsValidator)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.POST, WRITE_ENDPOINTS).hasAnyRole("ADMIN", "OPERADOR")
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtClaimsValidator),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
