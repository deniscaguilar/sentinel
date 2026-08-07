package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.SiteEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class SiteRepositoryAdapter implements SiteRepositoryPort {

    private final SiteJpaRepository jpaRepository;

    SiteRepositoryAdapter(SiteJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Site save(Site site) {
        return toDomain(jpaRepository.save(toEntity(site)));
    }

    @Override
    public Optional<Site> findById(UUID id) {
        return jpaRepository.findById(id).map(SiteRepositoryAdapter::toDomain);
    }

    @Override
    public List<Site> findAll(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").ascending());
        return jpaRepository.findAll(pageRequest).stream()
                .map(SiteRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    private static SiteEntity toEntity(Site site) {
        return new SiteEntity(
                site.id(), site.name(), site.address(), site.status(), site.createdAt(), site.tenantId());
    }

    private static Site toDomain(SiteEntity entity) {
        return new Site(
                entity.getId(), entity.getName(), entity.getAddress(), entity.getStatus(), entity.getCreatedAt(),
                entity.getTenantId());
    }
}
