package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.domain.model.ModelRollout;
import com.sentinel.devicefleet.domain.model.RolloutTarget;
import com.sentinel.devicefleet.infrastructure.persistence.entity.ModelRolloutEntity;
import com.sentinel.devicefleet.infrastructure.persistence.entity.RolloutTargetEntity;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * O rollout e seus alvos ({@link RolloutTarget}) são persistidos como duas tabelas
 * sem relação JPA @OneToMany — o mesmo padrão de agregado carregado/salvo em duas
 * consultas explícitas já usado por outros serviços do projeto (ex.:
 * correlation-enrichment-service, incident + incident_events), mais simples de
 * raciocinar do que cascade/orphanRemoval para uma lista pequena por rollout.
 */
@Component
class ModelRolloutRepositoryAdapter implements ModelRolloutRepositoryPort {

    private final ModelRolloutJpaRepository rolloutJpaRepository;
    private final RolloutTargetJpaRepository targetJpaRepository;

    ModelRolloutRepositoryAdapter(ModelRolloutJpaRepository rolloutJpaRepository, RolloutTargetJpaRepository targetJpaRepository) {
        this.rolloutJpaRepository = rolloutJpaRepository;
        this.targetJpaRepository = targetJpaRepository;
    }

    @Override
    @Transactional
    public ModelRollout save(ModelRollout rollout) {
        rolloutJpaRepository.save(toEntity(rollout));
        List<RolloutTargetEntity> targetEntities = rollout.targets().stream().map(this::toEntity).toList();
        targetJpaRepository.saveAll(targetEntities);
        return rollout;
    }

    @Override
    public Optional<ModelRollout> findById(UUID rolloutId) {
        return rolloutJpaRepository.findById(rolloutId).map(entity -> toDomain(entity, targetJpaRepository.findByRolloutId(rolloutId)));
    }

    private ModelRolloutEntity toEntity(ModelRollout rollout) {
        return new ModelRolloutEntity(rollout.id(), rollout.targetModelVersion(), rollout.status(), rollout.createdAt());
    }

    private RolloutTargetEntity toEntity(RolloutTarget target) {
        return new RolloutTargetEntity(
                target.id(), target.rolloutId(), target.gatewayId(), target.status(), target.sentAt(),
                target.confirmedAt(), target.failureReason());
    }

    private ModelRollout toDomain(ModelRolloutEntity entity, List<RolloutTargetEntity> targetEntities) {
        List<RolloutTarget> targets = targetEntities.stream().map(this::toDomain).toList();
        return new ModelRollout(entity.getId(), entity.getTargetModelVersion(), targets, entity.getStatus(), entity.getCreatedAt());
    }

    private RolloutTarget toDomain(RolloutTargetEntity entity) {
        return new RolloutTarget(
                entity.getId(), entity.getRolloutId(), entity.getGatewayId(), entity.getStatus(), entity.getSentAt(),
                entity.getConfirmedAt(), entity.getFailureReason());
    }
}
