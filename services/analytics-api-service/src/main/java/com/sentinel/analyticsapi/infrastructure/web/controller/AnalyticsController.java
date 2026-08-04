package com.sentinel.analyticsapi.infrastructure.web.controller;

import com.sentinel.analyticsapi.application.port.in.ExportIncidentsCsvUseCase;
import com.sentinel.analyticsapi.application.port.in.GetAnalyticsSummaryUseCase;
import com.sentinel.analyticsapi.application.port.in.GetHistoricalQueryResultUseCase;
import com.sentinel.analyticsapi.application.port.in.GetPeopleFlowUseCase;
import com.sentinel.analyticsapi.application.port.in.ListRecentIncidentsUseCase;
import com.sentinel.analyticsapi.application.port.in.StartHistoricalQueryUseCase;
import com.sentinel.analyticsapi.infrastructure.web.dto.HistoricalQueryResultResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.HistoricalQueryStartResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.PeopleFlowPointResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.RecentIncidentResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.SummaryResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF01-RF05: única API que o dashboard consome diretamente (specs/08-analytics-api-service-spec.md). */
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private static final String CSV_FORMAT = "csv";
    private static final int DEFAULT_RECENT_LIMIT = 20;

    private final GetAnalyticsSummaryUseCase getAnalyticsSummaryUseCase;
    private final GetPeopleFlowUseCase getPeopleFlowUseCase;
    private final ListRecentIncidentsUseCase listRecentIncidentsUseCase;
    private final ExportIncidentsCsvUseCase exportIncidentsCsvUseCase;
    private final StartHistoricalQueryUseCase startHistoricalQueryUseCase;
    private final GetHistoricalQueryResultUseCase getHistoricalQueryResultUseCase;

    public AnalyticsController(
            GetAnalyticsSummaryUseCase getAnalyticsSummaryUseCase,
            GetPeopleFlowUseCase getPeopleFlowUseCase,
            ListRecentIncidentsUseCase listRecentIncidentsUseCase,
            ExportIncidentsCsvUseCase exportIncidentsCsvUseCase,
            StartHistoricalQueryUseCase startHistoricalQueryUseCase,
            GetHistoricalQueryResultUseCase getHistoricalQueryResultUseCase) {
        this.getAnalyticsSummaryUseCase = getAnalyticsSummaryUseCase;
        this.getPeopleFlowUseCase = getPeopleFlowUseCase;
        this.listRecentIncidentsUseCase = listRecentIncidentsUseCase;
        this.exportIncidentsCsvUseCase = exportIncidentsCsvUseCase;
        this.startHistoricalQueryUseCase = startHistoricalQueryUseCase;
        this.getHistoricalQueryResultUseCase = getHistoricalQueryResultUseCase;
    }

    @GetMapping("/summary")
    public SummaryResponse summary(
            @RequestParam(name = "site_id") UUID siteId,
            @RequestParam Instant from,
            @RequestParam Instant to) {
        return SummaryResponse.from(getAnalyticsSummaryUseCase.getSummary(siteId, from, to));
    }

    @GetMapping("/people-flow")
    public List<PeopleFlowPointResponse> peopleFlow(
            @RequestParam(name = "site_id") UUID siteId,
            @RequestParam(name = "camera_id", required = false) UUID cameraId,
            @RequestParam Instant from,
            @RequestParam Instant to) {
        return getPeopleFlowUseCase.getPeopleFlow(siteId, cameraId, from, to).stream()
                .map(PeopleFlowPointResponse::from)
                .toList();
    }

    @GetMapping("/incidents/recent")
    public List<RecentIncidentResponse> recentIncidents(
            @RequestParam(name = "site_id") UUID siteId,
            @RequestParam(defaultValue = "" + DEFAULT_RECENT_LIMIT) int limit) {
        return listRecentIncidentsUseCase.listRecent(siteId, limit).stream()
                .map(RecentIncidentResponse::from)
                .toList();
    }

    @GetMapping("/export")
    public ResponseEntity<String> export(
            @RequestParam(name = "site_id") UUID siteId,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam String format) {
        if (!CSV_FORMAT.equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("formato de exportação não suportado: " + format);
        }
        String csv = exportIncidentsCsvUseCase.exportCsv(siteId, from, to);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"incidents.csv\"")
                .body(csv);
    }

    /** RF05: inicia a consulta assíncrona sobre dados históricos (Athena/S3) — não bloqueia aguardando o resultado (RNF01). */
    @PostMapping("/historical/query")
    public HistoricalQueryStartResponse startHistoricalQuery(
            @RequestParam(name = "site_id") UUID siteId,
            @RequestParam Instant from,
            @RequestParam Instant to) {
        return HistoricalQueryStartResponse.from(startHistoricalQueryUseCase.start(siteId, from, to));
    }

    @GetMapping("/historical/query/{queryExecutionId}")
    public HistoricalQueryResultResponse historicalQueryResult(@PathVariable String queryExecutionId) {
        return HistoricalQueryResultResponse.from(getHistoricalQueryResultUseCase.getResult(queryExecutionId));
    }
}
