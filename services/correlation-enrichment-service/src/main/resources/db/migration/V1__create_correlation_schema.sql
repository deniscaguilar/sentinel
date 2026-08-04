CREATE SCHEMA IF NOT EXISTS correlation;

CREATE TABLE correlation.incidents (
    id              uuid PRIMARY KEY,
    incident_type   text NOT NULL,
    site_id         uuid NOT NULL,
    camera_id       uuid NOT NULL,
    first_event_at  timestamptz NOT NULL,
    last_event_at   timestamptz NOT NULL,
    event_count     int NOT NULL,
    status          text NOT NULL,
    metadata        jsonb NOT NULL,
    alerted_at      timestamptz
);

CREATE INDEX idx_incidents_site_id ON correlation.incidents (site_id);
CREATE INDEX idx_incidents_last_event_at ON correlation.incidents (last_event_at);
-- RF02/RF03: consulta do incidente OPEN mais recente para correlacionar um novo evento
CREATE INDEX idx_incidents_open_lookup ON correlation.incidents (incident_type, site_id, camera_id, status, last_event_at DESC);

CREATE TABLE correlation.incident_events (
    id           uuid PRIMARY KEY,
    incident_id  uuid NOT NULL REFERENCES correlation.incidents (id),
    event_id     uuid NOT NULL,
    CONSTRAINT uq_incident_events_incident_id_event_id UNIQUE (incident_id, event_id)
);

CREATE INDEX idx_incident_events_incident_id ON correlation.incident_events (incident_id);

CREATE TABLE correlation.rule_configs (
    event_type            text PRIMARY KEY,
    dedup_window_seconds  int NOT NULL,
    alert_threshold       jsonb NOT NULL
);

-- RF04: regras padrão por event_type (specs/06-correlation-enrichment-service-spec.md e
-- specs/01-edge-agent-spec.md para os nomes dos campos de metadata) — ajustáveis via
-- PATCH /api/v1/rules/{event_type} sem redeploy (RNF01).
INSERT INTO correlation.rule_configs (event_type, dedup_window_seconds, alert_threshold) VALUES
    ('object.abandoned', 30, '{"minEventCount": 1, "metadataField": "stationary_seconds", "metadataMinValue": 120}'),
    ('person.loitering', 30, '{"minEventCount": 1, "metadataField": "duration_seconds", "metadataMinValue": 60}'),
    ('restricted_area.breach', 10, '{"minEventCount": 1}'),
    ('device_usage.detected', 10, '{"minEventCount": 1}'),
    ('queue.detected', 30, '{"minEventCount": 1}'),
    ('person.count', 10, '{"minEventCount": 2147483647}');
