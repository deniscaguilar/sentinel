package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * RNF02: todo endpoint requer autenticação, sem exceção — este serviço é
 * somente leitura/agregação (nenhum RF escreve estado próprio), então todos
 * os endpoints de negócio (incluindo {@code POST .../historical/query}, que
 * apenas inicia uma consulta, RF05) usam os mesmos READ_ROLES (mesmo
 * critério de leitura já usado por correlation-enrichment-service/
 * alerting-service/media-service para dados equivalentes).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info",
            // Erros (ex.: parâmetro obrigatório ausente) são resolvidos pelo
            // DefaultHandlerExceptionResolver e reencaminhados via forward
            // interno do container para /error — sem isso aqui, esse forward
            // cai em anyRequest().authenticated() e o status correto (400)
            // vira 403 antes de chegar ao cliente (achado do TESTE-E2E.md).
            "/error"
    };

    private static final String[] READ_ROLES = {"ADMIN", "OPERADOR", "VISUALIZADOR"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtClaimsValidator jwtClaimsValidator)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers("/api/v1/analytics/**").hasAnyRole(READ_ROLES)
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtClaimsValidator),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
