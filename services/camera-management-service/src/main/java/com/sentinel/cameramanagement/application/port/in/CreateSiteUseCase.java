package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Site;

public interface CreateSiteUseCase {

    Site createSite(String name, String address);
}
