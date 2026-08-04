package com.sentinel.auth.application.port.in;

public record AuthTokens(String accessToken, String refreshToken, long expiresInSeconds) {
}
