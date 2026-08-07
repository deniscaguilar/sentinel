package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.CreateSiteUseCase;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import java.time.Clock;
import java.util.UUID;

public class CreateSiteUseCaseImpl implements CreateSiteUseCase {

    private final SiteRepositoryPort siteRepository;
    private final Clock clock;

    public CreateSiteUseCaseImpl(SiteRepositoryPort siteRepository, Clock clock) {
        this.siteRepository = siteRepository;
        this.clock = clock;
    }

    @Override
    public Site createSite(String name, String address, UUID tenantId) {
        Site site = new Site(UUID.randomUUID(), name, address, SiteStatus.ATIVO, clock.instant(), tenantId);
        return siteRepository.save(site);
    }
}
