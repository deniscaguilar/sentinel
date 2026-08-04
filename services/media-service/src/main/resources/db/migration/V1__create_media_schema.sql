CREATE SCHEMA IF NOT EXISTS media;

CREATE TABLE media.media_files (
    id             uuid PRIMARY KEY,
    event_id       uuid NOT NULL,
    s3_key         text NOT NULL,
    content_type   text NOT NULL,
    size_bytes     bigint NOT NULL,
    storage_class  text NOT NULL,
    uploaded_at    timestamptz NOT NULL,
    expires_at     timestamptz NOT NULL,
    CONSTRAINT uq_media_files_event_id UNIQUE (event_id)
);

CREATE INDEX idx_media_files_storage_class_uploaded_at ON media.media_files (storage_class, uploaded_at);
CREATE INDEX idx_media_files_expires_at ON media.media_files (expires_at);
