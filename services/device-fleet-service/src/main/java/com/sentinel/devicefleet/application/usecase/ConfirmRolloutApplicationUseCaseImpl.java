package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.ConfirmRolloutApplicationUseCase;
import com.sentinel.devicefleet.application.port.in.RolloutAck;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.domain.model.ModelRollout;
import com.sentinel.devicefleet.domain.model.RolloutTarget;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * RNF02: aplica a confirmação (aplicado/falhou) de um gateway a seu {@link
 * RolloutTarget}. Um rollout ou gateway desconhecido no ack (ex.: rollout expirado,
 * mensagem duplicada de um episódio já resolvido) é descartado com log — não é falha
 * de infraestrutura.
 */
public class ConfirmRolloutApplicationUseCaseImpl implements ConfirmRolloutApplicationUseCase {

    private static final Logger log = LoggerFactory.getLogger(ConfirmRolloutApplicationUseCaseImpl.class);

    private final ModelRolloutRepositoryPort rolloutRepository;
    private final GatewayRepositoryPort gatewayRepository;

    public ConfirmRolloutApplicationUseCaseImpl(ModelRolloutRepositoryPort rolloutRepository, GatewayRepositoryPort gatewayRepository) {
        this.rolloutRepository = rolloutRepository;
        this.gatewayRepository = gatewayRepository;
    }

    @Override
    public void confirm(RolloutAck ack) {
        Optional<ModelRollout> rolloutOpt = rolloutRepository.findById(ack.rolloutId());
        if (rolloutOpt.isEmpty()) {
            log.warn("Ack recebido para rollout desconhecido {} — descartado", ack.rolloutId());
            return;
        }
        ModelRollout rollout = rolloutOpt.get();

        boolean isTarget = rollout.targets().stream().anyMatch(t -> t.gatewayId().equals(ack.gatewayId()));
        if (!isTarget) {
            log.warn("Ack recebido do gateway {} que não é alvo do rollout {} — descartado", ack.gatewayId(), ack.rolloutId());
            return;
        }

        List<RolloutTarget> updatedTargets = rollout.targets().stream()
                .map(target -> target.gatewayId().equals(ack.gatewayId()) ? applyAck(target, ack) : target)
                .collect(Collectors.toList());
        rolloutRepository.save(rollout.withTargets(updatedTargets));

        if (ack.applied()) {
            gatewayRepository.findById(ack.gatewayId())
                    .map(gateway -> gateway.withModelVersion(ack.appliedModelVersion()))
                    .ifPresent(gatewayRepository::save);
        }
    }

    private RolloutTarget applyAck(RolloutTarget target, RolloutAck ack) {
        return ack.applied()
                ? target.markApplied(ack.confirmedAt())
                : target.markFailed(ack.failureReason(), ack.confirmedAt());
    }
}
