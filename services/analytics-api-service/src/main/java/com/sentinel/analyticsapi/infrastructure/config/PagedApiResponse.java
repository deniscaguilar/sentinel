package com.sentinel.analyticsapi.infrastructure.config;

import java.util.List;

/** Formato de paginação padrão do projeto (specs/00-overview.md) — usado para desserializar as respostas de ambos os serviços consultados. */
record PagedApiResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
