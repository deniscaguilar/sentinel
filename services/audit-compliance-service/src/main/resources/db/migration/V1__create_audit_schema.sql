CREATE SCHEMA IF NOT EXISTS audit;

CREATE TABLE audit.audit_log (
    id              bigserial PRIMARY KEY,
    actor_user_id   uuid,
    action          text NOT NULL,
    resource_type   text NOT NULL,
    resource_id     text,
    details         jsonb,
    occurred_at     timestamptz NOT NULL
);

-- RF02: consulta filtrável por usuário/ação/período
CREATE INDEX idx_audit_log_actor_user_id ON audit.audit_log (actor_user_id);
CREATE INDEX idx_audit_log_action ON audit.audit_log (action);
CREATE INDEX idx_audit_log_occurred_at ON audit.audit_log (occurred_at);
CREATE INDEX idx_audit_log_resource ON audit.audit_log (resource_type, resource_id);

CREATE TABLE audit.retention_policies (
    resource_type   text PRIMARY KEY,
    retention_days  int NOT NULL
);

CREATE TABLE audit.retention_runs (
    id              uuid PRIMARY KEY,
    executed_at     timestamptz NOT NULL,
    resource_type   text NOT NULL,
    records_purged  int NOT NULL
);

CREATE INDEX idx_retention_runs_resource_type ON audit.retention_runs (resource_type, executed_at DESC);

-- RF03: prazos padrão do piloto (media/raw_event) — ajustáveis via
-- PATCH /api/v1/audit/retention-policies/{resourceType} sem redeploy.
INSERT INTO audit.retention_policies (resource_type, retention_days) VALUES
    ('media', 90),
    ('raw_event', 90);
