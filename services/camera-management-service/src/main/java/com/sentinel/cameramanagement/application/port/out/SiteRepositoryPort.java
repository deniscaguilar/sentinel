package com.sentinel.cameramanagement.application.port.out;

import com.sentinel.cameramanagement.domain.model.Site;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SiteRepositoryPort {

    Site save(Site site);

    Optional<Site> findById(UUID id);

    List<Site> findAll(int page, int size);

    long count();

    boolean existsById(UUID id);
}
