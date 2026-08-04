CREATE SCHEMA IF NOT EXISTS camera_mgmt;

CREATE TABLE camera_mgmt.sites (
    id         uuid PRIMARY KEY,
    name       text NOT NULL,
    address    text,
    status     text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE camera_mgmt.cameras (
    id         uuid PRIMARY KEY,
    site_id    uuid NOT NULL REFERENCES camera_mgmt.sites (id),
    model      text NOT NULL,
    rtsp_url   text NOT NULL,
    status     text NOT NULL,
    zones      jsonb NOT NULL DEFAULT '[]',
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_cameras_site_id ON camera_mgmt.cameras (site_id);

CREATE TABLE camera_mgmt.gateways (
    id            uuid PRIMARY KEY,
    site_id       uuid NOT NULL REFERENCES camera_mgmt.sites (id),
    model_version text NOT NULL,
    last_seen_at  timestamptz
);

CREATE INDEX idx_gateways_site_id ON camera_mgmt.gateways (site_id);

CREATE TABLE camera_mgmt.gateway_cameras (
    gateway_id uuid NOT NULL REFERENCES camera_mgmt.gateways (id),
    camera_id  uuid NOT NULL REFERENCES camera_mgmt.cameras (id),
    PRIMARY KEY (gateway_id, camera_id)
);

CREATE INDEX idx_gateway_cameras_camera_id ON camera_mgmt.gateway_cameras (camera_id);

CREATE TABLE camera_mgmt.camera_status_history (
    id              uuid PRIMARY KEY,
    camera_id       uuid NOT NULL REFERENCES camera_mgmt.cameras (id),
    previous_status text,
    new_status      text NOT NULL,
    changed_at      timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_camera_status_history_camera_id ON camera_mgmt.camera_status_history (camera_id);
