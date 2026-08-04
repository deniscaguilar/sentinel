package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.model.User;

public interface ListUsersUseCase {

    PagedResult<User> listUsers(int page, int size);
}
