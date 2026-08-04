package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.GatewayProvisioning;
import com.sentinel.devicefleet.application.port.out.GatewayAssociation;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.GatewayValidationPort;
import com.sentinel.devicefleet.application.port.out.IotDeviceRegistryPort;
import com.sentinel.devicefleet.application.port.out.IotProvisioningResult;
import com.sentinel.devicefleet.domain.exception.GatewayNotFoundException;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RF01: cobre sem contexto Spring — mocka os ports, como definido em architecture-patterns.md. */
class RegisterGatewayUseCaseImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-08-03T12:00:00Z"), ZoneOffset.UTC);

    private GatewayValidationPort gatewayValidationPort;
    private GatewayRepositoryPort gatewayRepository;
    private IotDeviceRegistryPort iotDeviceRegistry;
    private RegisterGatewayUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        gatewayValidationPort = mock(GatewayValidationPort.class);
        gatewayRepository = mock(GatewayRepositoryPort.class);
        iotDeviceRegistry = mock(IotDeviceRegistryPort.class);
        useCase = new RegisterGatewayUseCaseImpl(gatewayValidationPort, gatewayRepository, iotDeviceRegistry, FIXED_CLOCK);
    }

    @Test
    void registraNovoGatewayNaAwsIotEPersisteORegistroLocal() {
        UUID gatewayId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        when(gatewayRepository.findById(gatewayId)).thenReturn(Optional.empty());
        when(gatewayValidationPort.validate(gatewayId)).thenReturn(GatewayAssociation.of(siteId));
        IotProvisioningResult result = new IotProvisioningResult(
                "sentinel-gateway-" + gatewayId, "arn:thing", "arn:cert", "cert-pem", "key-pem", "endpoint");
        when(iotDeviceRegistry.provision("sentinel-gateway-" + gatewayId)).thenReturn(result);
        when(gatewayRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        GatewayProvisioning provisioning = useCase.registerGateway(gatewayId);

        assertThat(provisioning.alreadyProvisioned()).isFalse();
        assertThat(provisioning.certificatePem()).isEqualTo("cert-pem");
        assertThat(provisioning.privateKeyPem()).isEqualTo("key-pem");
        assertThat(provisioning.iotThingName()).isEqualTo("sentinel-gateway-" + gatewayId);

        var savedGatewayCaptor = org.mockito.ArgumentCaptor.forClass(Gateway.class);
        verify(gatewayRepository).save(savedGatewayCaptor.capture());
        Gateway saved = savedGatewayCaptor.getValue();
        assertThat(saved.id()).isEqualTo(gatewayId);
        assertThat(saved.siteId()).isEqualTo(siteId);
        assertThat(saved.status()).isEqualTo(GatewayStatus.OFFLINE);
        assertThat(saved.provisionedAt()).isEqualTo(FIXED_CLOCK.instant());
    }

    @Test
    void gatewayJaProvisionadoEhIdempotenteENaoChamaAwsIotNovamente() {
        UUID gatewayId = UUID.randomUUID();
        Gateway existing = Gateway.provisioned(gatewayId, UUID.randomUUID(), "sentinel-gateway-x", "arn:cert", FIXED_CLOCK.instant());
        when(gatewayRepository.findById(gatewayId)).thenReturn(Optional.of(existing));

        GatewayProvisioning provisioning = useCase.registerGateway(gatewayId);

        assertThat(provisioning.alreadyProvisioned()).isTrue();
        assertThat(provisioning.certificatePem()).isNull();
        assertThat(provisioning.privateKeyPem()).isNull();
        verify(iotDeviceRegistry, never()).provision(any());
        verify(gatewayValidationPort, never()).validate(any());
    }

    @Test
    void gatewayInexistenteNoCameraManagementLancaExcecaoDeDominio() {
        UUID gatewayId = UUID.randomUUID();
        when(gatewayRepository.findById(gatewayId)).thenReturn(Optional.empty());
        when(gatewayValidationPort.validate(gatewayId)).thenReturn(GatewayAssociation.notFound());

        assertThatThrownBy(() -> useCase.registerGateway(gatewayId)).isInstanceOf(GatewayNotFoundException.class);
        verify(iotDeviceRegistry, never()).provision(any());
    }
}
