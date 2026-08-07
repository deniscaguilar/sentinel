package com.sentinel.auth.application.port.out;

import com.sentinel.auth.domain.model.User;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {

    Optional<User> findByEmail(String email);

    Optional<User> findById(UUID id);

    boolean existsByEmail(String email);

    User save(User user);

    List<User> findAllByTenant(UUID tenantId, int page, int size);

    long countByTenant(UUID tenantId);
}
