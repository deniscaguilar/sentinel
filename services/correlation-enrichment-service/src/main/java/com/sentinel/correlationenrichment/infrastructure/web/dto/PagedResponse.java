package com.sentinel.correlationenrichment.infrastructure.web.dto;

import com.sentinel.correlationenrichment.application.port.in.PagedResult;

import java.util.List;
import java.util.function.Function;

public record PagedResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <S, T> PagedResponse<T> from(PagedResult<S> result, Function<S, T> mapper) {
        return new PagedResponse<>(
                result.content().stream().map(mapper).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }
}
