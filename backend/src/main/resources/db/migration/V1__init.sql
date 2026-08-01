-- Core schema for the Creator Performance Dashboard.
-- All timestamps are stored in UTC (timestamptz); wall-clock stream times use date/time columns.

CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    display_name    VARCHAR(100) NOT NULL,
    default_platform VARCHAR(30) NOT NULL DEFAULT 'TIKTOK',
    time_zone       VARCHAR(60)  NOT NULL DEFAULT 'UTC',
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE livestreams (
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title          VARCHAR(200) NOT NULL,
    stream_date    DATE NOT NULL,
    start_time     TIME,
    end_time       TIME,
    duration_minutes INTEGER,
    platform       VARCHAR(30) NOT NULL,
    category       VARCHAR(100),
    average_viewers INTEGER,
    peak_viewers   INTEGER,
    new_followers  INTEGER,
    likes          INTEGER,
    gifts_revenue  NUMERIC(12, 2),
    notes          TEXT,
    is_demo        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_livestreams_user_date ON livestreams (user_id, stream_date);

CREATE TABLE livestream_tags (
    livestream_id UUID NOT NULL REFERENCES livestreams (id) ON DELETE CASCADE,
    tag           VARCHAR(60) NOT NULL,
    PRIMARY KEY (livestream_id, tag)
);

CREATE TABLE videos (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    platform        VARCHAR(30) NOT NULL,
    published_at    TIMESTAMPTZ NOT NULL,
    content_category VARCHAR(60),
    game            VARCHAR(100),
    views           BIGINT,
    likes           INTEGER,
    comments        INTEGER,
    shares          INTEGER,
    saves           INTEGER,
    new_followers   INTEGER,
    duration_seconds INTEGER,
    video_url       VARCHAR(500),
    caption         TEXT,
    notes           TEXT,
    is_demo         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_videos_user_published ON videos (user_id, published_at);

CREATE TABLE video_hashtags (
    video_id UUID NOT NULL REFERENCES videos (id) ON DELETE CASCADE,
    hashtag  VARCHAR(80) NOT NULL,
    PRIMARY KEY (video_id, hashtag)
);

CREATE TABLE content_ideas (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'IDEA',
    category        VARCHAR(60),
    target_platform VARCHAR(30),
    priority        VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    planned_publish_date DATE,
    notes           TEXT,
    is_demo         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_content_ideas_user_status ON content_ideas (user_id, status);

CREATE TABLE stream_reviews (
    id               UUID PRIMARY KEY,
    livestream_id    UUID NOT NULL UNIQUE REFERENCES livestreams (id) ON DELETE CASCADE,
    went_well        TEXT,
    went_poorly      TEXT,
    memorable_moments TEXT,
    clip_timestamps  TEXT,
    technical_issues TEXT,
    next_stream_ideas TEXT,
    rating           INTEGER CHECK (rating BETWEEN 1 AND 10),
    created_at       TIMESTAMPTZ NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL
);

CREATE TABLE follower_snapshots (
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    snapshot_date  DATE NOT NULL,
    follower_count INTEGER NOT NULL,
    is_demo        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ NOT NULL,
    UNIQUE (user_id, snapshot_date)
);
CREATE INDEX idx_follower_snapshots_user_date ON follower_snapshots (user_id, snapshot_date);
