package com.sentinel.auditcompliance.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Toda a API exige autenticação. Diferente do padrão ADMIN/OPERADOR/
 * VISUALIZADOR usado nos demais serviços para leitura, aqui até a leitura
 * (RF02/RF04) é restrita a {@code ADMIN} — a trilha de auditoria expõe quem
 * fez o quê em toda a plataforma (login, alteração de cadastro, exclusão de
 * mídia), um dado mais sensível que os dados operacionais lidos por
 * OPERADOR/VISUALIZADOR nos outros serviços, e é o artefato usado para
 * demonstrar conformidade (specs/10-audit-compliance-service-spec.md,
 * Contexto de negócio).
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info"
    };

    private static final String[] ADMIN_ROLE = {"ADMIN"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtClaimsValidator jwtClaimsValidator)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers("/api/v1/audit/**").hasAnyRole(ADMIN_ROLE)
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtClaimsValidator),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
