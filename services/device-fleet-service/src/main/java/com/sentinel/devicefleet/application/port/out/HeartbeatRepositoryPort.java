package com.sentinel.devicefleet.application.port.out;

import com.sentinel.devicefleet.domain.model.HeartbeatSample;

import java.util.List;
import java.util.UUID;

public interface HeartbeatRepositoryPort {

    HeartbeatSample save(HeartbeatSample sample);

    List<HeartbeatSample> findRecentByGatewayId(UUID gatewayId, int limit);
}
