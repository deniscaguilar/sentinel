package com.sentinel.auth.infrastructure.persistence.repository;

import com.sentinel.auth.infrastructure.persistence.entity.UserEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    Page<UserEntity> findAllByTenantId(UUID tenantId, Pageable pageable);

    long countByTenantId(UUID tenantId);
}
