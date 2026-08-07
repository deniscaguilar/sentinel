package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Site;

import java.util.UUID;

public interface CreateSiteUseCase {

    Site createSite(String name, String address, UUID tenantId);
}
