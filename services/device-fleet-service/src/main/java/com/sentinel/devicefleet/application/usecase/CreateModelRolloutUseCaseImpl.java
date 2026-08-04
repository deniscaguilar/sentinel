package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.CreateModelRolloutUseCase;
import com.sentinel.devicefleet.application.port.out.CommandPublishException;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.IotCommandPublisherPort;
import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.domain.exception.GatewayNotFoundException;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.ModelRollout;
import com.sentinel.devicefleet.domain.model.RolloutTarget;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * RF04: cria o rollout e publica o comando de atualização para cada gateway alvo.
 * RNF02: uma falha ao publicar para um gateway específico não impede o envio aos
 * demais — o alvo fica marcado FAILED (distinto de "confirmou que aplicou") e pode ser
 * tratado individualmente depois.
 */
public class CreateModelRolloutUseCaseImpl implements CreateModelRolloutUseCase {

    private static final Logger log = LoggerFactory.getLogger(CreateModelRolloutUseCaseImpl.class);

    private final GatewayRepositoryPort gatewayRepository;
    private final ModelRolloutRepositoryPort rolloutRepository;
    private final IotCommandPublisherPort commandPublisher;
    private final Clock clock;

    public CreateModelRolloutUseCaseImpl(
            GatewayRepositoryPort gatewayRepository,
            ModelRolloutRepositoryPort rolloutRepository,
            IotCommandPublisherPort commandPublisher,
            Clock clock) {
        this.gatewayRepository = gatewayRepository;
        this.rolloutRepository = rolloutRepository;
        this.commandPublisher = commandPublisher;
        this.clock = clock;
    }

    @Override
    public ModelRollout createRollout(String targetModelVersion, Set<UUID> gatewayIds) {
        UUID rolloutId = UUID.randomUUID();
        List<RolloutTarget> targets = new ArrayList<>();
        for (UUID gatewayId : gatewayIds) {
            Gateway gateway = gatewayRepository.findById(gatewayId)
                    .orElseThrow(() -> new GatewayNotFoundException(gatewayId));
            targets.add(send(rolloutId, gateway, targetModelVersion));
        }

        ModelRollout rollout = ModelRollout.create(rolloutId, targetModelVersion, targets, clock.instant());
        return rolloutRepository.save(rollout);
    }

    private RolloutTarget send(UUID rolloutId, Gateway gateway, String targetModelVersion) {
        RolloutTarget target = RolloutTarget.pending(UUID.randomUUID(), rolloutId, gateway.id());
        try {
            commandPublisher.publishModelUpdateCommand(gateway.id(), gateway.siteId(), rolloutId, targetModelVersion);
            return target.markSent(clock.instant());
        } catch (CommandPublishException e) {
            log.error("Falha ao publicar comando de atualização de modelo para gateway {}", gateway.id(), e);
            return target.markPublishFailed(e.getMessage(), clock.instant());
        }
    }
}
