package com.sentinel.eventingestion.application.usecase;

import com.sentinel.eventingestion.application.port.in.ListRawEventsUseCase;
import com.sentinel.eventingestion.application.port.in.PagedResult;
import com.sentinel.eventingestion.application.port.out.RawEventFilter;
import com.sentinel.eventingestion.application.port.out.RawEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.RawEvent;

public class ListRawEventsUseCaseImpl implements ListRawEventsUseCase {

    private final RawEventRepositoryPort rawEventRepository;

    public ListRawEventsUseCaseImpl(RawEventRepositoryPort rawEventRepository) {
        this.rawEventRepository = rawEventRepository;
    }

    @Override
    public PagedResult<RawEvent> list(RawEventFilter filter, int page, int size) {
        return new PagedResult<>(
                rawEventRepository.search(filter, page, size), page, size, rawEventRepository.count(filter));
    }
}
