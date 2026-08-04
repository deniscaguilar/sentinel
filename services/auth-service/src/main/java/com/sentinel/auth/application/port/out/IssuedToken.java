package com.sentinel.auth.application.port.out;

import java.time.Instant;

public record IssuedToken(String token, Instant expiresAt) {
}
