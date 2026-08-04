package com.sentinel.media.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Diferente de camera-management-service (onde leituras são públicas), aqui
 * TODO endpoint de negócio exige autenticação: mídia é imagem/vídeo de
 * pessoas, dado pessoal mesmo sem biometria (mesma razão de negócio do RF05).
 *
 * - upload-url/confirm: escrita feita pelo edge-agent — ADMIN ou OPERADOR.
 * - view-url: leitura consumida pelo dashboard/analytics-api-service —
 *   qualquer role autenticada.
 * - DELETE (RF05, exclusão antecipada por compliance/LGPD): restrito a ADMIN,
 *   mais sensível que uma escrita comum.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info"
    };

    private static final String[] WRITE_ROLES = {"ADMIN", "OPERADOR"};
    private static final String[] READ_ROLES = {"ADMIN", "OPERADOR", "VISUALIZADOR"};
    private static final String[] DELETE_ROLES = {"ADMIN"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtClaimsValidator jwtClaimsValidator)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/media/**").hasAnyRole(READ_ROLES)
                        .requestMatchers(HttpMethod.POST, "/api/v1/media/**").hasAnyRole(WRITE_ROLES)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/media/**").hasAnyRole(DELETE_ROLES)
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtClaimsValidator),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
