package com.sentinel.analyticsapi.application.usecase;

import com.sentinel.analyticsapi.application.port.in.ExportIncidentsCsvUseCase;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF04: exportação de relatório de incidentes em CSV para um intervalo de datas. */
public class ExportIncidentsCsvUseCaseImpl implements ExportIncidentsCsvUseCase {

    private static final String HEADER =
            "id,incident_type,site_id,camera_id,first_event_at,last_event_at,event_count,status,alerted_at";
    private static final String LINE_SEPARATOR = "\n";

    private final IncidentPageLoader incidentPageLoader;

    public ExportIncidentsCsvUseCaseImpl(IncidentQueryPort incidentQueryPort, int pageSize, int maxPages) {
        this.incidentPageLoader = new IncidentPageLoader(incidentQueryPort, pageSize, maxPages);
    }

    @Override
    public String exportCsv(UUID siteId, Instant from, Instant to) {
        List<IncidentSummary> incidents = incidentPageLoader.loadAll(new IncidentQueryFilter(siteId, null, from, to));
        StringBuilder csv = new StringBuilder(HEADER).append(LINE_SEPARATOR);
        for (IncidentSummary incident : incidents) {
            csv.append(toRow(incident)).append(LINE_SEPARATOR);
        }
        return csv.toString();
    }

    private static String toRow(IncidentSummary incident) {
        return String.join(
                ",",
                incident.id().toString(),
                csvField(incident.incidentType()),
                incident.siteId().toString(),
                incident.cameraId() != null ? incident.cameraId().toString() : "",
                incident.firstEventAt().toString(),
                incident.lastEventAt().toString(),
                String.valueOf(incident.eventCount()),
                csvField(incident.status()),
                incident.alertedAt() != null ? incident.alertedAt().toString() : "");
    }

    private static String csvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuoting = value.contains(",") || value.contains("\"") || value.contains("\n");
        if (!needsQuoting) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
