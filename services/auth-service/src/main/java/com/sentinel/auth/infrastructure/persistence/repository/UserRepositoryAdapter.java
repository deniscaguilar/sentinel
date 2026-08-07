package com.sentinel.auth.infrastructure.persistence.repository;

import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.model.User;
import com.sentinel.auth.infrastructure.persistence.entity.UserEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;

    UserRepositoryAdapter(UserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public User save(User user) {
        UserEntity saved = jpaRepository.save(toEntity(user));
        return toDomain(saved);
    }

    @Override
    public List<User> findAllByTenant(UUID tenantId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").ascending());
        return jpaRepository.findAllByTenantId(tenantId, pageRequest).stream()
                .map(UserRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long countByTenant(UUID tenantId) {
        return jpaRepository.countByTenantId(tenantId);
    }

    private static UserEntity toEntity(User user) {
        return new UserEntity(
                user.id(),
                user.email(),
                user.passwordHash(),
                user.role(),
                user.active(),
                user.createdAt(),
                user.tenantId());
    }

    private static User toDomain(UserEntity entity) {
        return new User(
                entity.getId(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.getRole(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getTenantId());
    }
}
