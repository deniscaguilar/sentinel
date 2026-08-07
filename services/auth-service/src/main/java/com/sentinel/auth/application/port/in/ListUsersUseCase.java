package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.model.User;

import java.util.UUID;

public interface ListUsersUseCase {

    PagedResult<User> listUsers(UUID tenantId, int page, int size);
}
