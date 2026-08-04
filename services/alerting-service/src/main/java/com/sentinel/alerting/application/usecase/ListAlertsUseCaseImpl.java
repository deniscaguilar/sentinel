package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.in.ListAlertsUseCase;
import com.sentinel.alerting.application.port.in.PagedResult;
import com.sentinel.alerting.application.port.out.AlertFilter;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.domain.model.Alert;

/** RF04: histórico de alertas enviados, com status de entrega. */
public class ListAlertsUseCaseImpl implements ListAlertsUseCase {

    private final AlertRepositoryPort alertRepository;

    public ListAlertsUseCaseImpl(AlertRepositoryPort alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Override
    public PagedResult<Alert> list(AlertFilter filter, int page, int size) {
        return new PagedResult<>(alertRepository.search(filter, page, size), page, size, alertRepository.count(filter));
    }
}
