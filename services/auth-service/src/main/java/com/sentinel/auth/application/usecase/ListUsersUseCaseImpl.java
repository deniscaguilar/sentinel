package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.ListUsersUseCase;
import com.sentinel.auth.application.port.in.PagedResult;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.model.User;

import java.util.UUID;

public class ListUsersUseCaseImpl implements ListUsersUseCase {

    private final UserRepositoryPort userRepository;

    public ListUsersUseCaseImpl(UserRepositoryPort userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public PagedResult<User> listUsers(UUID tenantId, int page, int size) {
        return new PagedResult<>(
                userRepository.findAllByTenant(tenantId, page, size),
                page,
                size,
                userRepository.countByTenant(tenantId));
    }
}
