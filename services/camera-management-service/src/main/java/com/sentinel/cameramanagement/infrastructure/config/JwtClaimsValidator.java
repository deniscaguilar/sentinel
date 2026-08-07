package com.sentinel.cameramanagement.infrastructure.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;

import org.springframework.stereotype.Component;

import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.util.Date;
import java.util.Optional;

/** Valida localmente (via chave pública) os JWTs RS256 emitidos pelo auth-service. */
@Component
public class JwtClaimsValidator {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TENANT_ID = "tenant_id";

    private final AuthServicePublicKeyProvider publicKeyProvider;
    private final Clock clock;

    public JwtClaimsValidator(AuthServicePublicKeyProvider publicKeyProvider, Clock clock) {
        this.publicKeyProvider = publicKeyProvider;
        this.clock = clock;
    }

    public Optional<Claims> validate(String token) {
        Optional<RSAPublicKey> publicKey = publicKeyProvider.currentKey();
        if (publicKey.isEmpty()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(publicKey.get())
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static String roleClaim(Claims claims) {
        return claims.get(CLAIM_ROLE, String.class);
    }

    public static String tenantIdClaim(Claims claims) {
        return claims.get(CLAIM_TENANT_ID, String.class);
    }
}
