package com.sentinel.eventingestion.application.usecase;

import com.sentinel.eventingestion.application.port.in.ListRejectedEventsUseCase;
import com.sentinel.eventingestion.application.port.in.PagedResult;
import com.sentinel.eventingestion.application.port.out.RejectedEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.RejectedEvent;

public class ListRejectedEventsUseCaseImpl implements ListRejectedEventsUseCase {

    private final RejectedEventRepositoryPort rejectedEventRepository;

    public ListRejectedEventsUseCaseImpl(RejectedEventRepositoryPort rejectedEventRepository) {
        this.rejectedEventRepository = rejectedEventRepository;
    }

    @Override
    public PagedResult<RejectedEvent> list(int page, int size) {
        return new PagedResult<>(
                rejectedEventRepository.findRecent(page, size), page, size, rejectedEventRepository.count());
    }
}
