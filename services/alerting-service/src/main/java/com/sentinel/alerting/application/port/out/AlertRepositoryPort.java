package com.sentinel.alerting.application.port.out;

import com.sentinel.alerting.domain.model.Alert;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepositoryPort {

    Alert save(Alert alert);

    Optional<Alert> findById(UUID id);

    List<Alert> search(AlertFilter filter, int page, int size);

    long count(AlertFilter filter);
}
