package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.GatewayStatus;
import com.sentinel.devicefleet.infrastructure.persistence.entity.GatewayEntity;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class GatewayRepositoryAdapter implements GatewayRepositoryPort {

    private final GatewayJpaRepository jpaRepository;

    GatewayRepositoryAdapter(GatewayJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Gateway save(Gateway gateway) {
        return toDomain(jpaRepository.save(toEntity(gateway)));
    }

    @Override
    public Optional<Gateway> findById(UUID gatewayId) {
        return jpaRepository.findById(gatewayId).map(this::toDomain);
    }

    @Override
    public boolean existsById(UUID gatewayId) {
        return jpaRepository.existsById(gatewayId);
    }

    @Override
    public List<Gateway> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public Map<GatewayStatus, Long> countByStatus(UUID siteId) {
        Map<GatewayStatus, Long> counts = new EnumMap<>(GatewayStatus.class);
        for (GatewayJpaRepository.StatusCountProjection projection : jpaRepository.countGroupedByStatus(siteId)) {
            counts.put(projection.getStatus(), projection.getTotal());
        }
        return counts;
    }

    private GatewayEntity toEntity(Gateway gateway) {
        return new GatewayEntity(
                gateway.id(), gateway.siteId(), gateway.iotThingName(), gateway.iotCertificateArn(),
                gateway.modelVersion(), gateway.status(), gateway.lastHeartbeatAt(), gateway.offlineAlertedAt(),
                gateway.provisionedAt());
    }

    private Gateway toDomain(GatewayEntity entity) {
        return new Gateway(
                entity.getId(), entity.getSiteId(), entity.getIotThingName(), entity.getIotCertificateArn(),
                entity.getModelVersion(), entity.getStatus(), entity.getLastHeartbeatAt(), entity.getOfflineAlertedAt(),
                entity.getProvisionedAt());
    }
}
