package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.GetSiteUseCase;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Site;

import java.util.UUID;

public class GetSiteUseCaseImpl implements GetSiteUseCase {

    private final SiteRepositoryPort siteRepository;

    public GetSiteUseCaseImpl(SiteRepositoryPort siteRepository) {
        this.siteRepository = siteRepository;
    }

    @Override
    public Site getSite(UUID siteId) {
        return siteRepository.findById(siteId).orElseThrow(() -> new SiteNotFoundException(siteId));
    }
}
