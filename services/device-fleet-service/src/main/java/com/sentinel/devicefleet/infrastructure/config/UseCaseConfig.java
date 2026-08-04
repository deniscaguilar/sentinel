package com.sentinel.devicefleet.infrastructure.config;

import com.sentinel.devicefleet.application.port.in.ConfirmRolloutApplicationUseCase;
import com.sentinel.devicefleet.application.port.in.CreateModelRolloutUseCase;
import com.sentinel.devicefleet.application.port.in.GetFleetStatusUseCase;
import com.sentinel.devicefleet.application.port.in.GetGatewayTelemetryUseCase;
import com.sentinel.devicefleet.application.port.in.GetModelRolloutUseCase;
import com.sentinel.devicefleet.application.port.in.IngestTelemetryUseCase;
import com.sentinel.devicefleet.application.port.in.ReconcileGatewayStatusUseCase;
import com.sentinel.devicefleet.application.port.in.RegisterGatewayUseCase;
import com.sentinel.devicefleet.application.port.out.FleetAlertPublisherPort;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.GatewayValidationPort;
import com.sentinel.devicefleet.application.port.out.HeartbeatRepositoryPort;
import com.sentinel.devicefleet.application.port.out.IotCommandPublisherPort;
import com.sentinel.devicefleet.application.port.out.IotDeviceRegistryPort;
import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.application.usecase.ConfirmRolloutApplicationUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.CreateModelRolloutUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.GetFleetStatusUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.GetGatewayTelemetryUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.GetModelRolloutUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.IngestTelemetryUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.ReconcileGatewayStatusUseCaseImpl;
import com.sentinel.devicefleet.application.usecase.RegisterGatewayUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações Spring)
 * e os conecta aos adapters de infraestrutura — mantém application/usecase testável
 * sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public RegisterGatewayUseCase registerGatewayUseCase(
            GatewayValidationPort gatewayValidationPort,
            GatewayRepositoryPort gatewayRepository,
            IotDeviceRegistryPort iotDeviceRegistry,
            Clock clock) {
        return new RegisterGatewayUseCaseImpl(gatewayValidationPort, gatewayRepository, iotDeviceRegistry, clock);
    }

    @Bean
    public IngestTelemetryUseCase ingestTelemetryUseCase(
            GatewayRepositoryPort gatewayRepository, HeartbeatRepositoryPort heartbeatRepository) {
        return new IngestTelemetryUseCaseImpl(gatewayRepository, heartbeatRepository);
    }

    @Bean
    public GetFleetStatusUseCase getFleetStatusUseCase(GatewayRepositoryPort gatewayRepository) {
        return new GetFleetStatusUseCaseImpl(gatewayRepository);
    }

    @Bean
    public GetGatewayTelemetryUseCase getGatewayTelemetryUseCase(
            GatewayRepositoryPort gatewayRepository, HeartbeatRepositoryPort heartbeatRepository) {
        return new GetGatewayTelemetryUseCaseImpl(gatewayRepository, heartbeatRepository);
    }

    @Bean
    public CreateModelRolloutUseCase createModelRolloutUseCase(
            GatewayRepositoryPort gatewayRepository,
            ModelRolloutRepositoryPort rolloutRepository,
            IotCommandPublisherPort commandPublisher,
            Clock clock) {
        return new CreateModelRolloutUseCaseImpl(gatewayRepository, rolloutRepository, commandPublisher, clock);
    }

    @Bean
    public GetModelRolloutUseCase getModelRolloutUseCase(ModelRolloutRepositoryPort rolloutRepository) {
        return new GetModelRolloutUseCaseImpl(rolloutRepository);
    }

    @Bean
    public ConfirmRolloutApplicationUseCase confirmRolloutApplicationUseCase(
            ModelRolloutRepositoryPort rolloutRepository, GatewayRepositoryPort gatewayRepository) {
        return new ConfirmRolloutApplicationUseCaseImpl(rolloutRepository, gatewayRepository);
    }

    @Bean
    public ReconcileGatewayStatusUseCase reconcileGatewayStatusUseCase(
            GatewayRepositoryPort gatewayRepository,
            FleetAlertPublisherPort alertPublisher,
            FleetHeartbeatProperties heartbeatProperties,
            Clock clock) {
        return new ReconcileGatewayStatusUseCaseImpl(
                gatewayRepository, alertPublisher, heartbeatProperties.delayedAfter(),
                heartbeatProperties.offlineAfter(), clock);
    }
}
