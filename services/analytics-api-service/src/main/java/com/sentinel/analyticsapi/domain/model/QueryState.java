package com.sentinel.analyticsapi.domain.model;

/** RF05: estado de uma consulta histórica assíncrona via Athena. */
public enum QueryState {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED
}
