# Creator Performance Dashboard

A full-stack dashboard for tracking livestreams, content performance, audience growth,
and creator insights — built with **React + TypeScript** and **Java + Spring Boot**.

![CI](https://github.com/dodunlad3/creator-performance-dashboard/actions/workflows/ci.yml/badge.svg)

## The problem it solves

As a content creator streaming and posting gaming, tech and anime content, my
performance data lives inside each platform's app — fragmented, short-lived and hard
to compare. TikTok tells me how one video did; it doesn't tell me whether Tuesday
uploads beat weekend uploads, whether Brawlhalla clips outperform tech explainers,
or whether streaming actually grows my following faster than posting clips.

This dashboard is my own source of truth: every stream, video, follower count and
post-stream retrospective in one place, with analytics that answer the questions
platforms don't. Video stats and follower counts can be imported automatically from
TikTok's official Display API; everything the API doesn't expose (livestream metrics,
saves, per-video follower gains — and any other platform) is tracked through fast
manual entry, so the dashboard is never blocked on an API.

## Screenshots

| Dashboard | Analytics |
| --- | --- |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Analytics](docs/screenshots/analytics.png) |

| Livestreams | Idea board |
| --- | --- |
| ![Livestreams](docs/screenshots/livestreams.png) | ![Idea board](docs/screenshots/ideas.png) |

| Videos | Login |
| --- | --- |
| ![Videos](docs/screenshots/videos.png) | ![Login](docs/screenshots/login.png) |

*All screenshots show fictional demo data for the built-in demo creator.*

## Features

- **Authentication** — registration, login, logout, BCrypt password hashing, short-lived
  JWT access tokens and rotating single-use refresh tokens stored server-side as hashes.
- **Dashboard** — followers, views, posting/streaming totals, engagement rate, best video,
  best livestream, recent activity, and comparison against the previous period, with
  7/30/90-day and custom date filters.
- **Livestream tracking** — full CRUD with search, filters and pagination. Duration is
  calculated automatically from start/end times (including streams that cross midnight);
  gifts/revenue stored as an exact decimal.
- **Video & clip tracking** — full CRUD with search, sort and filters. Engagement count,
  engagement rate and view→follower conversion are computed automatically and safely
  (no division-by-zero surprises).
- **Content idea board** — kanban-style pipeline (Idea → Planned → Recording → Editing →
  Ready → Published → Archived) with priorities, categories and planned publish dates.
- **Post-stream reviews** — structured retrospective per stream: what went well/poorly,
  memorable moments, clip timestamps, technical issues, next-stream ideas, 1–10 rating.
- **Analytics** — follower growth, views and engagement over time, live viewer trends,
  performance by category/game, day of week, posting hour, hashtags and content format,
  plus a videos-vs-livestreams comparison. Groups with too few entries are explicitly
  flagged as low-sample so noise isn't mistaken for insight.
- **TikTok import (optional)** — OAuth connect via TikTok's Display API, then one-click
  sync of your public videos (views, likes, comments, shares, captions, hashtags) and a
  daily follower snapshot. Imports upsert by TikTok video id and never overwrite
  manual-only fields. OAuth tokens are stored AES-GCM encrypted and can be revoked
  from Settings.
- **Settings & data** — profile, default platform, time zone, CSV export, one-click
  demo data load/clear, and confirmation dialogs before destructive actions.

## Technology stack

| Layer | Technology |
| --- | --- |
| Frontend | React 19, TypeScript 5.9, Vite, Tailwind CSS 4, TanStack Query 5, Recharts |
| Backend | Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL 16, Flyway migrations |
| API docs | springdoc-openapi / Swagger UI |
| Testing | JUnit 5, Mockito, Testcontainers, Vitest, React Testing Library |
| Infra | Docker, Docker Compose, GitHub Actions CI |

## Architecture overview

```mermaid
flowchart LR
    subgraph Browser
        UI[React SPA<br/>TanStack Query]
    end
    subgraph "Spring Boot API"
        SEC[JWT auth filter]
        C[Controllers<br/>DTOs + validation]
        S[Services<br/>domain logic & analytics]
        R[Repositories<br/>Spring Data JPA]
    end
    DB[(PostgreSQL<br/>Flyway-managed schema)]

    UI -- "JSON /api/v1/*" --> SEC --> C --> S --> R --> DB
```

The backend follows a strict controller → service → repository layering. JPA entities
never leave the service layer; controllers exchange request/response DTOs shaped by
mappers, validation happens at the DTO boundary, and a central `@RestControllerAdvice`
produces one consistent error format for every failure. Analytics aggregations run
in the service layer over a user's date range — the right trade-off for
personal-scale data volumes, and trivially testable.

## Database model

```mermaid
erDiagram
    USERS ||--o{ LIVESTREAMS : owns
    USERS ||--o{ VIDEOS : owns
    USERS ||--o{ CONTENT_IDEAS : owns
    USERS ||--o{ FOLLOWER_SNAPSHOTS : records
    USERS ||--o{ REFRESH_TOKENS : has
    LIVESTREAMS ||--o| STREAM_REVIEWS : "reviewed by"
    LIVESTREAMS ||--o{ LIVESTREAM_TAGS : tagged
    VIDEOS ||--o{ VIDEO_HASHTAGS : tagged

    USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar display_name
        varchar default_platform
        varchar time_zone
    }
    LIVESTREAMS {
        uuid id PK
        uuid user_id FK
        varchar title
        date stream_date
        time start_time
        time end_time
        int duration_minutes
        int average_viewers
        int peak_viewers
        numeric gifts_revenue
        boolean is_demo
    }
    VIDEOS {
        uuid id PK
        uuid user_id FK
        varchar title
        timestamptz published_at
        varchar content_category
        varchar game
        bigint views
        int likes
        int comments
        int shares
        int saves
        boolean is_demo
    }
    CONTENT_IDEAS {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar status
        varchar priority
        date planned_publish_date
    }
    STREAM_REVIEWS {
        uuid id PK
        uuid livestream_id FK
        text went_well
        text went_poorly
        int rating
    }
    FOLLOWER_SNAPSHOTS {
        uuid id PK
        uuid user_id FK
        date snapshot_date
        int follower_count
    }
```

Time handling: instants (video publish times, audit columns) are stored as UTC
`timestamptz` and converted using the user's IANA time zone for display and for
bucketing analytics by day/hour. Stream date/start/end are wall-clock values by
nature and stored as `date`/`time`.

## Getting started

### Option 1 — Docker Compose (recommended)

Prerequisites: Docker with the Compose plugin.

```bash
git clone https://github.com/dodunlad3/creator-performance-dashboard.git
cd creator-performance-dashboard

cp .env.example .env
# Edit .env: set POSTGRES_PASSWORD and JWT_SECRET (openssl rand -base64 48)

docker compose up --build
```

- App: http://localhost:3000
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### Option 2 — run services directly

Prerequisites: Java 21, Node 22+, PostgreSQL 16.

```bash
# 1. Database
createdb creatordash

# 2. Backend (see backend/.env.example for all variables)
cd backend
DB_URL=jdbc:postgresql://localhost:5432/creatordash \
DB_USERNAME=creatordash \
DB_PASSWORD=<your-password> \
JWT_SECRET=$(openssl rand -base64 48) \
mvn spring-boot:run

# 3. Frontend (separate terminal; dev server proxies /api to :8080)
cd frontend
npm install
npm run dev              # http://localhost:5173
```

### Environment variables

All configuration is environment-driven; nothing sensitive is committed.

| Variable | Where | Purpose |
| --- | --- | --- |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `.env` (compose) | Database name and credentials |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | backend | JDBC connection |
| `JWT_SECRET` | backend | Base64 HMAC key, ≥32 decoded bytes — generate with `openssl rand -base64 48` |
| `JWT_ACCESS_TTL` / `JWT_REFRESH_TTL` | backend (optional) | Token lifetimes (ISO-8601 durations) |
| `CORS_ALLOWED_ORIGINS` | backend (optional) | Comma-separated allowed origins |
| `VITE_API_URL` | frontend (optional) | API base URL; empty = same origin |
| `TIKTOK_CLIENT_KEY` / `TIKTOK_CLIENT_SECRET` | backend (optional) | TikTok developer app credentials; blank = integration disabled |
| `TIKTOK_REDIRECT_URI` / `TIKTOK_FRONTEND_REDIRECT` | backend (optional) | OAuth callback URL and post-connect redirect |

The backend fails fast at startup if `JWT_SECRET` is missing or too short.

### TikTok import setup (optional)

1. Create an app at [developers.tiktok.com](https://developers.tiktok.com) and add the
   **Login Kit** and **Display API** products with scopes `user.info.basic`,
   `user.info.stats` and `video.list`.
2. Register the redirect URI (`http://localhost:8080/api/v1/tiktok/callback` for local use).
3. Put the client key/secret in your `.env` and restart the backend.
4. In the app: **Settings → Connected accounts → Connect TikTok**, authorize, then
   **Sync from TikTok**.

TikTok rejects `localhost` redirect URIs, so local development needs an HTTPS tunnel.
On Windows, `scripts/connect-tiktok.ps1` automates the whole setup: it creates `.env`
with generated secrets, prompts for your TikTok credentials, starts a free
cloudflared tunnel and prints the exact redirect URI to paste into the portal.

Until TikTok approves the app through their review process it runs in sandbox mode,
where only test users added in the developer portal can authorize. The API provides
views/likes/comments/shares per video and the current follower count; it does **not**
expose livestream analytics, saves or per-video follower gains — those stay manual.

### Demo data

Register any account, then go to **Settings → Load demo data**. This seeds ~60 days of
fictional history for a gaming/tech/anime creator (Brawlhalla streams, gaming clips,
tech posts, anime discussion content). Demo entries are flagged in the database and
**Clear demo data** removes exactly those rows, leaving your real entries untouched.

## Testing

```bash
# Backend — unit + integration tests (integration tests spin up a real
# PostgreSQL via Testcontainers, so Docker must be running)
cd backend && mvn verify

# Frontend — Vitest + React Testing Library
cd frontend && npm test
```

Coverage focus: auth flows (registration, login, refresh rotation, unauthorized
access), livestream/video CRUD with ownership isolation between users, input
validation and error shapes, analytics aggregation, engagement-rate and duration
edge cases (zero views, overnight streams), a full login form workflow, and
dashboard rendering against a mocked API.

## API documentation

Interactive OpenAPI docs are served by the running backend at
`/swagger-ui.html` (spec at `/v3/api-docs`). Curl examples for every endpoint
group live in [docs/api-examples.md](docs/api-examples.md).

## Project structure

```
├── backend/
│   └── src/main/java/com/creatordash/
│       ├── auth/          # registration, login, refresh-token rotation
│       ├── user/          # profile & settings
│       ├── livestream/    # livestream CRUD + filtering
│       ├── video/         # video CRUD + computed engagement metrics
│       ├── idea/          # content idea board
│       ├── review/        # post-stream retrospectives
│       ├── follower/      # follower snapshots
│       ├── analytics/     # aggregations for dashboard & analytics pages
│       ├── tiktok/        # TikTok Display API OAuth + stats import
│       ├── data/          # demo seeding + CSV export
│       ├── security/      # JWT service, auth filter, principal
│       ├── config/        # security, CORS, OpenAPI, typed properties
│       └── common/        # shared DTOs, error handling, calculations
├── frontend/
│   └── src/
│       ├── api/           # typed API client with auto token refresh
│       ├── auth/          # auth context + route guard
│       ├── components/    # UI primitives, forms, layout, toasts
│       ├── lib/           # pure calc/format helpers (unit tested)
│       └── pages/         # dashboard, livestreams, videos, ideas, analytics, settings
├── docs/                  # screenshots, API examples
├── docker-compose.yml
└── .github/workflows/ci.yml
```

## Security considerations

- Passwords hashed with BCrypt; raw passwords never logged or stored.
- Access tokens are short-lived (15 min); refresh tokens are opaque 384-bit random
  values, stored only as SHA-256 hashes, rotated on every use and revocable.
- Every query is scoped to the authenticated user — one user can never read or
  modify another user's records (covered by an integration test).
- All input validated at the API boundary; consistent error responses never leak
  stack traces or internals.
- Secrets come exclusively from environment variables; `.env` is gitignored and
  only `.env.example` placeholders are committed.
- Login failures return the same message for unknown email and wrong password.

## Current limitations

- The TikTok import covers what the Display API exposes: video views/likes/comments/
  shares and the current follower count. Livestream analytics, saves and per-video
  follower gains have no public API and stay manual, as do other platforms
  (YouTube/Twitch importers would follow the same pattern).
- A fresh TikTok developer app runs in sandbox mode until it passes TikTok's app
  review, so only registered test users can authorize it.
- Sync is on-demand from Settings; there is no background scheduler yet.
- Single-user focus: no roles, teams or sharing.
- Analytics aggregates in the service layer; at much larger data volumes these should
  move into SQL aggregate queries.
- No password reset flow or email verification.
- The frontend ships as one bundle (~220 kB gzipped, mostly the charting library);
  route-level code splitting would improve first paint.
- The idea board uses a status dropdown rather than drag-and-drop.

## Future improvements

- Scheduled background TikTok syncs (daily follower snapshots without opening the app).
- YouTube/Twitch importers following the same `tiktok/` module pattern.
- Password reset via email, and account deletion.
- Route-based code splitting and a PWA shell for mobile.
- Drag-and-drop kanban with optimistic updates.
- Scheduled follower snapshots and reminders.
- Upgrade path: Spring Boot 4 / Spring Framework 7 once the ecosystem settles.

## Lessons learned

- **Time zones are a feature, not an afterthought.** Storing publish times in UTC and
  bucketing analytics in the user's zone is the difference between "posted Tuesday
  23:30" and "posted Wednesday" being wrong half the year.
- **Refresh token rotation is cheap insurance.** Hashing stored tokens and revoking on
  use adds little code but changes the impact of a leaked token completely.
- **Small-sample honesty matters in analytics.** Early on, one lucky video made a
  hashtag look magical. Flagging low-sample groups in the API itself keeps the UI
  honest everywhere that data appears.
- **Testcontainers beats H2.** Integration tests against real PostgreSQL caught
  schema/dialect issues an in-memory database would have hidden.
- **DTO boundaries pay off quickly.** Keeping entities out of controllers made it
  painless to add computed fields (engagement rate, duration) without leaking
  persistence details.

## License

[MIT](LICENSE)
