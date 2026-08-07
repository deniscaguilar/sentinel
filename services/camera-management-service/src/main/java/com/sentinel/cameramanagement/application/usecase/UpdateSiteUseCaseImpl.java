package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.UpdateSiteUseCase;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import java.util.UUID;

public class UpdateSiteUseCaseImpl implements UpdateSiteUseCase {

    private final SiteRepositoryPort siteRepository;

    public UpdateSiteUseCaseImpl(SiteRepositoryPort siteRepository) {
        this.siteRepository = siteRepository;
    }

    @Override
    public Site updateSite(UUID siteId, String name, String address, SiteStatus status) {
        Site existing = siteRepository.findById(siteId).orElseThrow(() -> new SiteNotFoundException(siteId));
        Site updated = new Site(existing.id(), name, address, status, existing.createdAt(), existing.tenantId());
        return siteRepository.save(updated);
    }
}
