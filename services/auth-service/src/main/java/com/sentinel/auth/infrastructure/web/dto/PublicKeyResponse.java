package com.sentinel.auth.infrastructure.web.dto;

public record PublicKeyResponse(String algorithm, String publicKeyPem) {
}
