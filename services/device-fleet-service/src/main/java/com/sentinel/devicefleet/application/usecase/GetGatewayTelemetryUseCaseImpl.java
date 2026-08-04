package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.GatewayTelemetry;
import com.sentinel.devicefleet.application.port.in.GetGatewayTelemetryUseCase;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.HeartbeatRepositoryPort;
import com.sentinel.devicefleet.domain.exception.GatewayNotFoundException;
import com.sentinel.devicefleet.domain.model.Gateway;

import java.util.UUID;

public class GetGatewayTelemetryUseCaseImpl implements GetGatewayTelemetryUseCase {

    private static final int RECENT_HEARTBEATS_LIMIT = 50;

    private final GatewayRepositoryPort gatewayRepository;
    private final HeartbeatRepositoryPort heartbeatRepository;

    public GetGatewayTelemetryUseCaseImpl(GatewayRepositoryPort gatewayRepository, HeartbeatRepositoryPort heartbeatRepository) {
        this.gatewayRepository = gatewayRepository;
        this.heartbeatRepository = heartbeatRepository;
    }

    @Override
    public GatewayTelemetry getTelemetry(UUID gatewayId) {
        Gateway gateway = gatewayRepository.findById(gatewayId).orElseThrow(() -> new GatewayNotFoundException(gatewayId));
        return new GatewayTelemetry(gateway, heartbeatRepository.findRecentByGatewayId(gatewayId, RECENT_HEARTBEATS_LIMIT));
    }
}
