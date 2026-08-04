package com.sentinel.analyticsapi.application.port.out;

import java.util.List;

/** Espelha o formato de paginação padrão do projeto (specs/00-overview.md). */
public record PagedResult<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
