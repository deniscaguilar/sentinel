package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.ChangeUserRoleUseCase;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.UserNotFoundException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import java.util.UUID;

public class ChangeUserRoleUseCaseImpl implements ChangeUserRoleUseCase {

    private final UserRepositoryPort userRepository;

    public ChangeUserRoleUseCaseImpl(UserRepositoryPort userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User changeRole(UUID tenantId, UUID userId, Role newRole) {
        User user = userRepository.findById(userId)
                .filter(found -> found.tenantId().equals(tenantId))
                .orElseThrow(() -> new UserNotFoundException(userId));

        return userRepository.save(user.withRole(newRole));
    }
}
