package com.sentinel.analyticsapi.infrastructure.config;

import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.domain.exception.HistoricalQueryNotFoundException;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryRequest;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;
import com.sentinel.analyticsapi.domain.model.QueryState;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.athena.AthenaClient;
import software.amazon.awssdk.services.athena.model.ColumnInfo;
import software.amazon.awssdk.services.athena.model.Datum;
import software.amazon.awssdk.services.athena.model.GetQueryExecutionResponse;
import software.amazon.awssdk.services.athena.model.GetQueryResultsResponse;
import software.amazon.awssdk.services.athena.model.InvalidRequestException;
import software.amazon.awssdk.services.athena.model.QueryExecutionState;
import software.amazon.awssdk.services.athena.model.Row;
import software.amazon.awssdk.services.athena.model.StartQueryExecutionResponse;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * RF05: consulta dados históricos de eventos via Athena sobre S3 —
 * agregação de contagem de eventos por tipo/dia no site e período pedidos.
 * {@code executionParameters} (query parameterizada, {@code ?}) evita
 * concatenar site_id/datas diretamente na query SQL.
 */
@Component
class AthenaHistoricalQueryAdapter implements HistoricalEventQueryPort {

    private static final DateTimeFormatter ATHENA_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneOffset.UTC);

    private final AthenaClient athenaClient;
    private final AthenaProperties properties;

    AthenaHistoricalQueryAdapter(AthenaClient athenaClient, AthenaProperties properties) {
        this.athenaClient = athenaClient;
        this.properties = properties;
    }

    @Override
    public HistoricalQueryHandle startQuery(HistoricalQueryRequest request) {
        StartQueryExecutionResponse response = athenaClient.startQueryExecution(builder -> builder
                .queryString(buildQuery())
                .queryExecutionContext(ctx -> ctx.catalog(properties.catalog()).database(properties.database()))
                .resultConfiguration(result -> result.outputLocation(properties.outputLocation()))
                .workGroup(properties.workgroup())
                .executionParameters(
                        request.siteId().toString(),
                        ATHENA_TIMESTAMP_FORMAT.format(request.from()),
                        ATHENA_TIMESTAMP_FORMAT.format(request.to())));
        return new HistoricalQueryHandle(response.queryExecutionId(), QueryState.QUEUED);
    }

    @Override
    public HistoricalQueryResult fetchResult(String queryExecutionId) {
        GetQueryExecutionResponse execution = getQueryExecutionOrThrow(queryExecutionId);
        QueryExecutionState sdkState = execution.queryExecution().status().state();
        QueryState state = mapState(sdkState);

        if (state != QueryState.SUCCEEDED) {
            String failureReason = state == QueryState.FAILED
                    ? execution.queryExecution().status().stateChangeReason()
                    : null;
            return new HistoricalQueryResult(queryExecutionId, state, List.of(), List.of(), failureReason);
        }

        GetQueryResultsResponse results = athenaClient.getQueryResults(b -> b.queryExecutionId(queryExecutionId));
        List<String> columns = results.resultSet().resultSetMetadata().columnInfo().stream()
                .map(ColumnInfo::name)
                .toList();
        List<Map<String, String>> rows = toRows(columns, results.resultSet().rows());
        return new HistoricalQueryResult(queryExecutionId, state, columns, rows, null);
    }

    private GetQueryExecutionResponse getQueryExecutionOrThrow(String queryExecutionId) {
        try {
            return athenaClient.getQueryExecution(b -> b.queryExecutionId(queryExecutionId));
        } catch (InvalidRequestException e) {
            throw new HistoricalQueryNotFoundException(queryExecutionId);
        }
    }

    private String buildQuery() {
        String table = properties.database() + "." + properties.eventsTable();
        return "SELECT event_type, CAST(date_trunc('day', detected_at) AS varchar) AS day, COUNT(*) AS event_count "
                + "FROM " + table + " "
                + "WHERE site_id = ? AND detected_at BETWEEN CAST(? AS timestamp) AND CAST(? AS timestamp) "
                + "GROUP BY event_type, date_trunc('day', detected_at) "
                + "ORDER BY 2, 1";
    }

    /** A primeira linha da primeira página do GetQueryResults repete o cabeçalho de colunas (comportamento documentado da API). */
    private static List<Map<String, String>> toRows(List<String> columns, List<Row> sdkRows) {
        List<Map<String, String>> rows = new ArrayList<>();
        for (int rowIndex = 1; rowIndex < sdkRows.size(); rowIndex++) {
            List<Datum> data = sdkRows.get(rowIndex).data();
            Map<String, String> row = new LinkedHashMap<>();
            for (int col = 0; col < columns.size() && col < data.size(); col++) {
                row.put(columns.get(col), data.get(col).varCharValue());
            }
            rows.add(row);
        }
        return rows;
    }

    private static QueryState mapState(QueryExecutionState sdkState) {
        return switch (sdkState) {
            case QUEUED -> QueryState.QUEUED;
            case RUNNING -> QueryState.RUNNING;
            case SUCCEEDED -> QueryState.SUCCEEDED;
            case FAILED -> QueryState.FAILED;
            case CANCELLED -> QueryState.CANCELLED;
            default -> QueryState.FAILED;
        };
    }
}
