CREATE SCHEMA IF NOT EXISTS device_fleet;

CREATE TABLE device_fleet.gateways (
    id                   uuid PRIMARY KEY,
    site_id              uuid NOT NULL,
    iot_thing_name       text NOT NULL,
    iot_certificate_arn  text NOT NULL,
    model_version        text,
    status               text NOT NULL,
    last_heartbeat_at    timestamptz,
    offline_alerted_at   timestamptz,
    provisioned_at       timestamptz NOT NULL,
    CONSTRAINT uq_gateways_iot_thing_name UNIQUE (iot_thing_name)
);

CREATE INDEX idx_gateways_site_id ON device_fleet.gateways (site_id);
-- RF03: agregação de status da frota (online/offline/atrasada) e RF05: varredura
-- periódica de reconciliação — ambas filtram/agrupam por status e last_heartbeat_at.
CREATE INDEX idx_gateways_status ON device_fleet.gateways (status);
CREATE INDEX idx_gateways_last_heartbeat_at ON device_fleet.gateways (last_heartbeat_at);

CREATE TABLE device_fleet.heartbeats (
    id                 bigserial PRIMARY KEY,
    gateway_id         uuid NOT NULL REFERENCES device_fleet.gateways (id),
    cpu_pct            numeric,
    gpu_pct            numeric,
    fps                numeric,
    cameras_connected  int,
    received_at        timestamptz NOT NULL
);

-- RF03: histórico de telemetria de um gateway, mais recente primeiro
CREATE INDEX idx_heartbeats_gateway_id_received_at ON device_fleet.heartbeats (gateway_id, received_at DESC);

CREATE TABLE device_fleet.model_rollouts (
    id                    uuid PRIMARY KEY,
    target_model_version  text NOT NULL,
    status                text NOT NULL,
    created_at            timestamptz NOT NULL
);

-- RF04/RNF02: alvo individual de um rollout, com status de envio/confirmação de
-- aplicação por gateway — substitui a coluna gateway_ids uuid[] do modelo de dados
-- literal do spec (ver specs/progress.md, Log de decisões) para permitir rastrear
-- "confirmou que aplicou" por gateway, não apenas por rollout como um todo.
CREATE TABLE device_fleet.rollout_targets (
    id              uuid PRIMARY KEY,
    rollout_id      uuid NOT NULL REFERENCES device_fleet.model_rollouts (id),
    gateway_id      uuid NOT NULL REFERENCES device_fleet.gateways (id),
    status          text NOT NULL,
    sent_at         timestamptz,
    confirmed_at    timestamptz,
    failure_reason  text,
    CONSTRAINT uq_rollout_targets_rollout_gateway UNIQUE (rollout_id, gateway_id)
);

CREATE INDEX idx_rollout_targets_rollout_id ON device_fleet.rollout_targets (rollout_id);
CREATE INDEX idx_rollout_targets_gateway_id ON device_fleet.rollout_targets (gateway_id);
