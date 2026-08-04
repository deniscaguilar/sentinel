package com.sentinel.cameramanagement.application.port.out;

import com.sentinel.cameramanagement.domain.model.Gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GatewayRepositoryPort {

    Gateway save(Gateway gateway);

    Optional<Gateway> findById(UUID id);

    List<Gateway> findAll(int page, int size);

    long count();
}
