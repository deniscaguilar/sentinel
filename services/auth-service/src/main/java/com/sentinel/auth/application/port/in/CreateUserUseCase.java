package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.exception.UserAlreadyExistsException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import java.util.UUID;

public interface CreateUserUseCase {

    /**
     * @throws UserAlreadyExistsException se já existir usuário com o mesmo e-mail
     */
    User createUser(String email, String rawPassword, Role role, UUID tenantId);
}
