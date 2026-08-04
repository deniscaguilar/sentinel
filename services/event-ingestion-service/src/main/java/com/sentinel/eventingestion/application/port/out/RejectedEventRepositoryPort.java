package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.RejectedEvent;

import java.util.List;

public interface RejectedEventRepositoryPort {

    RejectedEvent save(RejectedEvent rejectedEvent);

    List<RejectedEvent> findRecent(int page, int size);

    long count();
}
