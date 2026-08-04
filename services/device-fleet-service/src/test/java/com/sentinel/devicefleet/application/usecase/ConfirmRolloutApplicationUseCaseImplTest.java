package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.RolloutAck;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.ModelRollout;
import com.sentinel.devicefleet.domain.model.RolloutStatus;
import com.sentinel.devicefleet.domain.model.RolloutTarget;
import com.sentinel.devicefleet.domain.model.RolloutTargetStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RNF02: confirmação de aplicação (não apenas "enviei", mas "o gateway confirmou que aplicou"). */
class ConfirmRolloutApplicationUseCaseImplTest {

    private ModelRolloutRepositoryPort rolloutRepository;
    private GatewayRepositoryPort gatewayRepository;
    private ConfirmRolloutApplicationUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        rolloutRepository = mock(ModelRolloutRepositoryPort.class);
        gatewayRepository = mock(GatewayRepositoryPort.class);
        when(rolloutRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        useCase = new ConfirmRolloutApplicationUseCaseImpl(rolloutRepository, gatewayRepository);
    }

    @Test
    void ackDeAplicacaoMarcaAlvoComoAplicadoEAtualizaVersaoDoGateway() {
        UUID rolloutId = UUID.randomUUID();
        UUID gatewayId = UUID.randomUUID();
        RolloutTarget target = RolloutTarget.pending(UUID.randomUUID(), rolloutId, gatewayId).markSent(Instant.now());
        ModelRollout rollout = ModelRollout.create(rolloutId, "yolox-v2", List.of(target), Instant.now());
        when(rolloutRepository.findById(rolloutId)).thenReturn(Optional.of(rollout));
        Gateway gateway = Gateway.provisioned(gatewayId, UUID.randomUUID(), "thing", "arn", Instant.now());
        when(gatewayRepository.findById(gatewayId)).thenReturn(Optional.of(gateway));

        RolloutAck ack = new RolloutAck(rolloutId, gatewayId, true, "yolox-v2", null, Instant.now());
        useCase.confirm(ack);

        var rolloutCaptor = org.mockito.ArgumentCaptor.forClass(ModelRollout.class);
        verify(rolloutRepository).save(rolloutCaptor.capture());
        assertThat(rolloutCaptor.getValue().status()).isEqualTo(RolloutStatus.COMPLETED);
        assertThat(rolloutCaptor.getValue().targets().get(0).status()).isEqualTo(RolloutTargetStatus.APPLIED);

        var gatewayCaptor = org.mockito.ArgumentCaptor.forClass(Gateway.class);
        verify(gatewayRepository).save(gatewayCaptor.capture());
        assertThat(gatewayCaptor.getValue().modelVersion()).isEqualTo("yolox-v2");
    }

    @Test
    void ackDeFalhaMarcaAlvoComoFalhoENaoAtualizaVersaoDoGateway() {
        UUID rolloutId = UUID.randomUUID();
        UUID gatewayId = UUID.randomUUID();
        RolloutTarget target = RolloutTarget.pending(UUID.randomUUID(), rolloutId, gatewayId).markSent(Instant.now());
        ModelRollout rollout = ModelRollout.create(rolloutId, "yolox-v2", List.of(target), Instant.now());
        when(rolloutRepository.findById(rolloutId)).thenReturn(Optional.of(rollout));

        RolloutAck ack = new RolloutAck(rolloutId, gatewayId, false, null, "espaço em disco insuficiente", Instant.now());
        useCase.confirm(ack);

        var rolloutCaptor = org.mockito.ArgumentCaptor.forClass(ModelRollout.class);
        verify(rolloutRepository).save(rolloutCaptor.capture());
        assertThat(rolloutCaptor.getValue().status()).isEqualTo(RolloutStatus.FAILED);
        assertThat(rolloutCaptor.getValue().targets().get(0).failureReason()).isEqualTo("espaço em disco insuficiente");
        verify(gatewayRepository, never()).save(any());
    }

    @Test
    void ackParaRolloutDesconhecidoEhDescartadoSemErro() {
        UUID rolloutId = UUID.randomUUID();
        when(rolloutRepository.findById(rolloutId)).thenReturn(Optional.empty());

        useCase.confirm(new RolloutAck(rolloutId, UUID.randomUUID(), true, "v2", null, Instant.now()));

        verify(rolloutRepository, never()).save(any());
    }
}
