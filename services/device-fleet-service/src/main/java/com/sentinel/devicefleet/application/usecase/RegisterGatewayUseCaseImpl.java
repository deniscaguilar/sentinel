package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.GatewayProvisioning;
import com.sentinel.devicefleet.application.port.in.RegisterGatewayUseCase;
import com.sentinel.devicefleet.application.port.out.GatewayAssociation;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.GatewayValidationPort;
import com.sentinel.devicefleet.application.port.out.IotDeviceRegistryPort;
import com.sentinel.devicefleet.application.port.out.IotProvisioningResult;
import com.sentinel.devicefleet.domain.exception.GatewayNotFoundException;
import com.sentinel.devicefleet.domain.model.Gateway;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/**
 * RF01: valida o gateway (e seu site associado) no camera-management-service, registra
 * um Thing com certificado X.509 novo na AWS IoT Device Management e persiste o
 * registro local. Idempotente: uma segunda chamada para o mesmo gatewayId não repete o
 * registro na AWS (o certificado já foi emitido e a chave privada não pode ser
 * reobtida) — apenas retorna o registro existente com {@code alreadyProvisioned = true}.
 */
public class RegisterGatewayUseCaseImpl implements RegisterGatewayUseCase {

    private static final String THING_NAME_PREFIX = "sentinel-gateway-";

    private final GatewayValidationPort gatewayValidationPort;
    private final GatewayRepositoryPort gatewayRepository;
    private final IotDeviceRegistryPort iotDeviceRegistry;
    private final Clock clock;

    public RegisterGatewayUseCaseImpl(
            GatewayValidationPort gatewayValidationPort,
            GatewayRepositoryPort gatewayRepository,
            IotDeviceRegistryPort iotDeviceRegistry,
            Clock clock) {
        this.gatewayValidationPort = gatewayValidationPort;
        this.gatewayRepository = gatewayRepository;
        this.iotDeviceRegistry = iotDeviceRegistry;
        this.clock = clock;
    }

    @Override
    public GatewayProvisioning registerGateway(UUID gatewayId) {
        Optional<Gateway> existing = gatewayRepository.findById(gatewayId);
        if (existing.isPresent()) {
            Gateway gateway = existing.get();
            return new GatewayProvisioning(
                    gateway.id(), gateway.iotThingName(), gateway.iotCertificateArn(), null, null, null, true);
        }

        GatewayAssociation association = gatewayValidationPort.validate(gatewayId);
        if (!association.found()) {
            throw new GatewayNotFoundException(gatewayId);
        }

        String thingName = THING_NAME_PREFIX + gatewayId;
        IotProvisioningResult result = iotDeviceRegistry.provision(thingName);

        Gateway gateway = Gateway.provisioned(
                gatewayId, association.siteId(), result.thingName(), result.certificateArn(), clock.instant());
        gatewayRepository.save(gateway);

        return new GatewayProvisioning(
                gatewayId, result.thingName(), result.certificateArn(), result.certificatePem(),
                result.privateKeyPem(), result.iotEndpoint(), false);
    }
}
