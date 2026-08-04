package com.sentinel.auth.domain.exception;

public class RefreshTokenRevokedException extends RuntimeException {

    public RefreshTokenRevokedException() {
        super("Refresh token revogado");
    }
}
