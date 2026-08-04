package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Site;

import java.util.UUID;

public interface GetSiteUseCase {

    Site getSite(UUID siteId);
}
