CREATE SCHEMA IF NOT EXISTS alerting;

CREATE TABLE alerting.alerts (
    id               uuid PRIMARY KEY,
    incident_id      uuid NOT NULL,
    site_id          uuid NOT NULL,
    channel          text NOT NULL,
    recipient        text NOT NULL,
    status           text NOT NULL,
    sent_at          timestamptz,
    acknowledged_at  timestamptz,
    acknowledged_by  uuid
);

CREATE INDEX idx_alerts_site_id ON alerting.alerts (site_id);
CREATE INDEX idx_alerts_incident_id ON alerting.alerts (incident_id);
CREATE INDEX idx_alerts_status ON alerting.alerts (status);
CREATE INDEX idx_alerts_sent_at ON alerting.alerts (sent_at);

CREATE TABLE alerting.notification_rules (
    id             uuid PRIMARY KEY,
    site_id        uuid NOT NULL,
    incident_type  text NOT NULL,
    channel        text NOT NULL,
    recipients     text[] NOT NULL,
    CONSTRAINT uq_notification_rules_site_type_channel UNIQUE (site_id, incident_type, channel)
);

-- RF02: consulta de destinatário(s) por site/tipo de incidente ao processar um incidente alertável
CREATE INDEX idx_notification_rules_lookup ON alerting.notification_rules (site_id, incident_type);
