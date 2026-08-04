package com.sentinel.analyticsapi.infrastructure.config;

import com.sentinel.analyticsapi.application.port.in.ExportIncidentsCsvUseCase;
import com.sentinel.analyticsapi.application.port.in.GetAnalyticsSummaryUseCase;
import com.sentinel.analyticsapi.application.port.in.GetHistoricalQueryResultUseCase;
import com.sentinel.analyticsapi.application.port.in.GetPeopleFlowUseCase;
import com.sentinel.analyticsapi.application.port.in.ListRecentIncidentsUseCase;
import com.sentinel.analyticsapi.application.port.in.StartHistoricalQueryUseCase;
import com.sentinel.analyticsapi.application.port.out.AlertQueryPort;
import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.MediaLinkPort;
import com.sentinel.analyticsapi.application.usecase.ExportIncidentsCsvUseCaseImpl;
import com.sentinel.analyticsapi.application.usecase.GetAnalyticsSummaryUseCaseImpl;
import com.sentinel.analyticsapi.application.usecase.GetHistoricalQueryResultUseCaseImpl;
import com.sentinel.analyticsapi.application.usecase.GetPeopleFlowUseCaseImpl;
import com.sentinel.analyticsapi.application.usecase.ListRecentIncidentsUseCaseImpl;
import com.sentinel.analyticsapi.application.usecase.StartHistoricalQueryUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem
 * anotações Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public GetAnalyticsSummaryUseCase getAnalyticsSummaryUseCase(
            IncidentQueryPort incidentQueryPort, AlertQueryPort alertQueryPort, AnalyticsProperties properties) {
        return new GetAnalyticsSummaryUseCaseImpl(
                incidentQueryPort, alertQueryPort, properties.incidentsPageSize(), properties.maxPagesPerQuery());
    }

    @Bean
    public GetPeopleFlowUseCase getPeopleFlowUseCase(IncidentQueryPort incidentQueryPort, AnalyticsProperties properties) {
        return new GetPeopleFlowUseCaseImpl(incidentQueryPort, properties.incidentsPageSize(), properties.maxPagesPerQuery());
    }

    @Bean
    public ListRecentIncidentsUseCase listRecentIncidentsUseCase(
            IncidentQueryPort incidentQueryPort, MediaLinkPort mediaLinkPort) {
        return new ListRecentIncidentsUseCaseImpl(incidentQueryPort, mediaLinkPort);
    }

    @Bean
    public ExportIncidentsCsvUseCase exportIncidentsCsvUseCase(
            IncidentQueryPort incidentQueryPort, AnalyticsProperties properties) {
        return new ExportIncidentsCsvUseCaseImpl(incidentQueryPort, properties.incidentsPageSize(), properties.maxPagesPerQuery());
    }

    @Bean
    public StartHistoricalQueryUseCase startHistoricalQueryUseCase(HistoricalEventQueryPort historicalEventQueryPort) {
        return new StartHistoricalQueryUseCaseImpl(historicalEventQueryPort);
    }

    @Bean
    public GetHistoricalQueryResultUseCase getHistoricalQueryResultUseCase(HistoricalEventQueryPort historicalEventQueryPort) {
        return new GetHistoricalQueryResultUseCaseImpl(historicalEventQueryPort);
    }
}
