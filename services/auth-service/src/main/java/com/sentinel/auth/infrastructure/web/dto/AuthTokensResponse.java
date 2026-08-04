package com.sentinel.auth.infrastructure.web.dto;

import com.sentinel.auth.application.port.in.AuthTokens;

public record AuthTokensResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn) {

    private static final String TOKEN_TYPE = "Bearer";

    public static AuthTokensResponse from(AuthTokens tokens) {
        return new AuthTokensResponse(tokens.accessToken(), tokens.refreshToken(), TOKEN_TYPE, tokens.expiresInSeconds());
    }
}
