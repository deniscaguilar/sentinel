package com.sentinel.auth.infrastructure.persistence.repository;

import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.infrastructure.persistence.entity.RefreshTokenEntity;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
class RefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository jpaRepository;

    RefreshTokenRepositoryAdapter(RefreshTokenJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        UUID id = refreshToken.id() != null ? refreshToken.id() : UUID.randomUUID();
        RefreshTokenEntity entity = new RefreshTokenEntity(
                id,
                refreshToken.userId(),
                refreshToken.tokenHash(),
                refreshToken.expiresAt(),
                refreshToken.revoked());
        RefreshTokenEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(RefreshTokenRepositoryAdapter::toDomain);
    }

    private static RefreshToken toDomain(RefreshTokenEntity entity) {
        return new RefreshToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.isRevoked());
    }
}
