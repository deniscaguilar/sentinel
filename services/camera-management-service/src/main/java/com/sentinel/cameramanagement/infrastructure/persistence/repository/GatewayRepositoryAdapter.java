package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Gateway;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.GatewayCameraEntity;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.GatewayEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
class GatewayRepositoryAdapter implements GatewayRepositoryPort {

    private final GatewayJpaRepository gatewayJpaRepository;
    private final GatewayCameraJpaRepository gatewayCameraJpaRepository;

    GatewayRepositoryAdapter(
            GatewayJpaRepository gatewayJpaRepository, GatewayCameraJpaRepository gatewayCameraJpaRepository) {
        this.gatewayJpaRepository = gatewayJpaRepository;
        this.gatewayCameraJpaRepository = gatewayCameraJpaRepository;
    }

    @Override
    @Transactional
    public Gateway save(Gateway gateway) {
        GatewayEntity saved = gatewayJpaRepository.save(toEntity(gateway));

        gatewayCameraJpaRepository.deleteByGatewayId(saved.getId());
        List<GatewayCameraEntity> associations = gateway.cameraIds().stream()
                .map(cameraId -> new GatewayCameraEntity(saved.getId(), cameraId))
                .toList();
        gatewayCameraJpaRepository.saveAll(associations);

        return toDomain(saved, gateway.cameraIds());
    }

    @Override
    public Optional<Gateway> findById(UUID id) {
        return gatewayJpaRepository.findById(id).map(entity -> toDomain(entity, cameraIdsOf(id)));
    }

    @Override
    public List<Gateway> findAll(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").ascending());
        return gatewayJpaRepository.findAll(pageRequest).stream()
                .map(entity -> toDomain(entity, cameraIdsOf(entity.getId())))
                .toList();
    }

    @Override
    public long count() {
        return gatewayJpaRepository.count();
    }

    private Set<UUID> cameraIdsOf(UUID gatewayId) {
        return gatewayCameraJpaRepository.findByGatewayId(gatewayId).stream()
                .map(GatewayCameraEntity::getCameraId)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static GatewayEntity toEntity(Gateway gateway) {
        return new GatewayEntity(
                gateway.id(), gateway.siteId(), gateway.modelVersion(), gateway.lastSeenAt(), gateway.tenantId());
    }

    private static Gateway toDomain(GatewayEntity entity, Set<UUID> cameraIds) {
        return new Gateway(
                entity.getId(), entity.getSiteId(), entity.getModelVersion(), entity.getLastSeenAt(), cameraIds,
                entity.getTenantId());
    }
}
