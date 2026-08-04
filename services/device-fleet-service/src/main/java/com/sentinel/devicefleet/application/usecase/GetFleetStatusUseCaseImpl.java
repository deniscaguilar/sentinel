package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.FleetStatus;
import com.sentinel.devicefleet.application.port.in.GetFleetStatusUseCase;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import java.util.Map;

public class GetFleetStatusUseCaseImpl implements GetFleetStatusUseCase {

    private final GatewayRepositoryPort gatewayRepository;

    public GetFleetStatusUseCaseImpl(GatewayRepositoryPort gatewayRepository) {
        this.gatewayRepository = gatewayRepository;
    }

    @Override
    public FleetStatus getFleetStatus() {
        Map<GatewayStatus, Long> counts = gatewayRepository.countByStatus();
        return new FleetStatus(
                counts.getOrDefault(GatewayStatus.ONLINE, 0L),
                counts.getOrDefault(GatewayStatus.DELAYED, 0L),
                counts.getOrDefault(GatewayStatus.OFFLINE, 0L));
    }
}
