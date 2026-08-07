package com.sentinel.cameramanagement.infrastructure.config;

import io.jsonwebtoken.Claims;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Valida o JWT localmente via chave pública do auth-service e popula o
 * SecurityContext — nenhuma chamada síncrona ao auth-service por requisição.
 */
class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtClaimsValidator jwtClaimsValidator;

    JwtAuthenticationFilter(JwtClaimsValidator jwtClaimsValidator) {
        this.jwtClaimsValidator = jwtClaimsValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(AUTH_HEADER);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            authenticate(header.substring(BEARER_PREFIX.length()));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(String token) {
        Optional<Claims> claims = jwtClaimsValidator.validate(token);
        if (claims.isEmpty()) {
            SecurityContextHolder.clearContext();
            return;
        }

        String role = JwtClaimsValidator.roleClaim(claims.get());
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(ROLE_PREFIX + role));
        AuthenticatedUser principal = new AuthenticatedUser(
                UUID.fromString(claims.get().getSubject()),
                UUID.fromString(JwtClaimsValidator.tenantIdClaim(claims.get())));
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
