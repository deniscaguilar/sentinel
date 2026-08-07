package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Gateway;

import java.util.Set;
import java.util.UUID;

public interface CreateGatewayUseCase {

    Gateway createGateway(UUID siteId, String modelVersion, Set<UUID> cameraIds, UUID tenantId);
}
