package com.sentinel.auth.domain.exception;

public class TooManyLoginAttemptsException extends RuntimeException {

    public TooManyLoginAttemptsException() {
        super("Muitas tentativas de login — tente novamente mais tarde");
    }
}
