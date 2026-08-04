package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.ListSitesUseCase;
import com.sentinel.cameramanagement.application.port.in.PagedResult;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Site;

public class ListSitesUseCaseImpl implements ListSitesUseCase {

    private final SiteRepositoryPort siteRepository;

    public ListSitesUseCaseImpl(SiteRepositoryPort siteRepository) {
        this.siteRepository = siteRepository;
    }

    @Override
    public PagedResult<Site> listSites(int page, int size) {
        return new PagedResult<>(siteRepository.findAll(page, size), page, size, siteRepository.count());
    }
}
