package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.ListCamerasBySiteUseCase;
import com.sentinel.cameramanagement.application.port.in.PagedResult;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public class ListCamerasBySiteUseCaseImpl implements ListCamerasBySiteUseCase {

    private final SiteRepositoryPort siteRepository;
    private final CameraRepositoryPort cameraRepository;

    public ListCamerasBySiteUseCaseImpl(SiteRepositoryPort siteRepository, CameraRepositoryPort cameraRepository) {
        this.siteRepository = siteRepository;
        this.cameraRepository = cameraRepository;
    }

    @Override
    public PagedResult<Camera> listCamerasBySite(UUID siteId, int page, int size) {
        if (!siteRepository.existsById(siteId)) {
            throw new SiteNotFoundException(siteId);
        }
        return new PagedResult<>(
                cameraRepository.findBySiteId(siteId, page, size),
                page,
                size,
                cameraRepository.countBySiteId(siteId));
    }
}
