-- TikTok Display API integration: per-user connection with encrypted tokens,
-- and an external id on videos so API imports upsert instead of duplicating.

CREATE TABLE tiktok_connections (
    id                UUID PRIMARY KEY,
    user_id           UUID NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    open_id           VARCHAR(128) NOT NULL,
    tiktok_display_name VARCHAR(100),
    access_token      TEXT NOT NULL,
    refresh_token     TEXT NOT NULL,
    access_token_expires_at TIMESTAMPTZ NOT NULL,
    scope             VARCHAR(255),
    last_sync_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL
);

ALTER TABLE videos ADD COLUMN external_id VARCHAR(64);
CREATE UNIQUE INDEX idx_videos_user_external
    ON videos (user_id, external_id) WHERE external_id IS NOT NULL;
