package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.application.port.out.HeartbeatRepositoryPort;
import com.sentinel.devicefleet.domain.model.HeartbeatSample;
import com.sentinel.devicefleet.infrastructure.persistence.entity.HeartbeatEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class HeartbeatRepositoryAdapter implements HeartbeatRepositoryPort {

    private final HeartbeatJpaRepository jpaRepository;

    HeartbeatRepositoryAdapter(HeartbeatJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public HeartbeatSample save(HeartbeatSample sample) {
        return toDomain(jpaRepository.save(toEntity(sample)));
    }

    @Override
    public List<HeartbeatSample> findRecentByGatewayId(UUID gatewayId, int limit) {
        return jpaRepository.findByGatewayIdOrderByReceivedAtDesc(gatewayId, PageRequest.of(0, limit)).stream()
                .map(this::toDomain)
                .toList();
    }

    private HeartbeatEntity toEntity(HeartbeatSample sample) {
        return new HeartbeatEntity(
                sample.id(), sample.gatewayId(), sample.cpuPct(), sample.gpuPct(), sample.fps(),
                sample.camerasConnected(), sample.receivedAt());
    }

    private HeartbeatSample toDomain(HeartbeatEntity entity) {
        return new HeartbeatSample(
                entity.getId(), entity.getGatewayId(), entity.getCpuPct(), entity.getGpuPct(), entity.getFps(),
                entity.getCamerasConnected(), entity.getReceivedAt());
    }
}
