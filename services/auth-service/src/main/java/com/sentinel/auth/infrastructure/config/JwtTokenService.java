package com.sentinel.auth.infrastructure.config;

import com.sentinel.auth.application.port.out.IssuedToken;
import com.sentinel.auth.application.port.out.TokenIssuerPort;
import com.sentinel.auth.domain.model.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;

/**
 * Emite e valida JWTs RS256 (RNF02). A chave privada nunca sai deste serviço;
 * a chave pública é distribuída via {@code GET /api/v1/auth/public-key} para os
 * demais serviços validarem localmente, sem chamada síncrona a cada requisição.
 */
@Component
public class JwtTokenService implements TokenIssuerPort {

    private static final String ISSUER = "sentinel-auth-service";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_TENANT_ID = "tenant_id";

    private final RsaKeyProvider keyProvider;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public JwtTokenService(RsaKeyProvider keyProvider, JwtProperties jwtProperties, Clock clock) {
        this.keyProvider = keyProvider;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    @Override
    public IssuedToken issueAccessToken(User user) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(jwtProperties.accessTokenTtl());

        String token = Jwts.builder()
                .issuer(ISSUER)
                .subject(user.id().toString())
                .claim(CLAIM_EMAIL, user.email())
                .claim(CLAIM_ROLE, user.role().name())
                .claim(CLAIM_TENANT_ID, user.tenantId().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(keyProvider.privateKey(), Jwts.SIG.RS256)
                .compact();

        return new IssuedToken(token, expiresAt);
    }

    /**
     * @throws JwtException se a assinatura for inválida, o token estiver expirado
     *                       ou malformado
     */
    public Claims validate(String token) {
        return Jwts.parser()
                .verifyWith(keyProvider.publicKey())
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static String roleClaim(Claims claims) {
        return claims.get(CLAIM_ROLE, String.class);
    }

    public static String tenantIdClaim(Claims claims) {
        return claims.get(CLAIM_TENANT_ID, String.class);
    }
}
