package com.sentinel.auth.domain.exception;

public class UserAlreadyExistsException extends RuntimeException {

    public UserAlreadyExistsException(String email) {
        super("Já existe um usuário com o e-mail " + email);
    }
}
