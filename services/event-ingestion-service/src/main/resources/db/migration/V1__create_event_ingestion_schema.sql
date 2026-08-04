CREATE SCHEMA IF NOT EXISTS event_ingestion;

CREATE TABLE event_ingestion.raw_events (
    id             uuid PRIMARY KEY,
    event_type     text NOT NULL,
    site_id        uuid NOT NULL,
    camera_id      uuid NOT NULL,
    gateway_id     uuid NOT NULL,
    detected_at    timestamptz NOT NULL,
    received_at    timestamptz NOT NULL,
    confidence     double precision NOT NULL,
    metadata       jsonb NOT NULL,
    media_ref      text,
    schema_version text NOT NULL
);

CREATE INDEX idx_raw_events_received_at ON event_ingestion.raw_events (received_at);
CREATE INDEX idx_raw_events_site_id ON event_ingestion.raw_events (site_id);
CREATE INDEX idx_raw_events_camera_id ON event_ingestion.raw_events (camera_id);

CREATE TABLE event_ingestion.rejected_events (
    id          uuid PRIMARY KEY,
    payload     jsonb NOT NULL,
    reason      text NOT NULL,
    received_at timestamptz NOT NULL
);

CREATE INDEX idx_rejected_events_received_at ON event_ingestion.rejected_events (received_at);
