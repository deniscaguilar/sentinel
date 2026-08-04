package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import java.util.UUID;

public interface UpdateSiteUseCase {

    Site updateSite(UUID siteId, String name, String address, SiteStatus status);
}
