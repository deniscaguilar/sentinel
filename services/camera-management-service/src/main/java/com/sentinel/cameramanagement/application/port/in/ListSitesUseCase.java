package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Site;

public interface ListSitesUseCase {

    PagedResult<Site> listSites(int page, int size);
}
