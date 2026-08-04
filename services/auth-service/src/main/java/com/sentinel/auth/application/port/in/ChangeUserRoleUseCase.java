package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.exception.UserNotFoundException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import java.util.UUID;

public interface ChangeUserRoleUseCase {

    /**
     * @throws UserNotFoundException se o usuário não existir
     */
    User changeRole(UUID userId, Role newRole);
}
