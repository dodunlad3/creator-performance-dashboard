# API request examples

All endpoints are prefixed with `/api/v1`. Authenticated requests require an
`Authorization: Bearer <accessToken>` header. Interactive docs: `/swagger-ui.html`.

## Auth

```bash
# Register (returns access + refresh tokens and the user profile)
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"creator@example.com","password":"a-strong-password","displayName":"NovaByte"}'

# Login
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"creator@example.com","password":"a-strong-password"}'

# Rotate the refresh token for a new pair
curl -s -X POST http://localhost:8080/api/v1/auth/refresh \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refreshToken>"}'

# Logout (revokes the refresh token)
curl -s -X POST http://localhost:8080/api/v1/auth/logout \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refreshToken>"}'
```

## Profile

```bash
TOKEN=<accessToken>

curl -s http://localhost:8080/api/v1/users/me -H "Authorization: Bearer $TOKEN"

curl -s -X PUT http://localhost:8080/api/v1/users/me \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"displayName":"NovaByte","defaultPlatform":"TIKTOK","timeZone":"America/New_York"}'
```

## Livestreams

```bash
# Create (duration is derived from the times: 150 minutes)
curl -s -X POST http://localhost:8080/api/v1/livestreams \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{
    "title": "Brawlhalla ranked grind",
    "streamDate": "2026-07-10",
    "startTime": "19:00",
    "endTime": "21:30",
    "platform": "TIKTOK",
    "category": "Brawlhalla",
    "averageViewers": 45,
    "peakViewers": 120,
    "newFollowers": 18,
    "likes": 900,
    "giftsRevenue": 12.50,
    "tags": ["brawlhalla", "ranked"]
  }'

# Search + filter + paginate
curl -s "http://localhost:8080/api/v1/livestreams?q=ranked&platform=TIKTOK&dateFrom=2026-07-01&page=0&size=20&sort=streamDate&direction=desc" \
  -H "Authorization: Bearer $TOKEN"

# Update / delete
curl -s -X PUT http://localhost:8080/api/v1/livestreams/<id> -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{ ...same shape as create... }'
curl -s -X DELETE http://localhost:8080/api/v1/livestreams/<id> -H "Authorization: Bearer $TOKEN"
```

## Post-stream review

```bash
curl -s -X PUT http://localhost:8080/api/v1/livestreams/<id>/review \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{
    "wentWell": "Viewer matches kept chat active all night",
    "wentPoorly": "Slow first 30 minutes",
    "clipTimestamps": "00:42:10 4-stock comeback",
    "rating": 8
  }'

curl -s http://localhost:8080/api/v1/livestreams/<id>/review -H "Authorization: Bearer $TOKEN"
```

## Videos

```bash
# Create (engagement metrics are computed in the response)
curl -s -X POST http://localhost:8080/api/v1/videos \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{
    "title": "This combo broke my opponent",
    "platform": "TIKTOK",
    "publishedAt": "2026-07-12T18:30:00",
    "contentCategory": "Gaming",
    "game": "Brawlhalla",
    "views": 10000,
    "likes": 800,
    "comments": 60,
    "shares": 40,
    "saves": 50,
    "newFollowers": 25,
    "durationSeconds": 34,
    "hashtags": ["#brawlhalla", "gaming"]
  }'

# Sort by views, filter by game
curl -s "http://localhost:8080/api/v1/videos?game=Brawlhalla&sort=views&direction=desc" \
  -H "Authorization: Bearer $TOKEN"
```

## Content ideas

```bash
curl -s -X POST http://localhost:8080/api/v1/ideas \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"0 to Diamond series","status":"IDEA","priority":"HIGH","category":"Gaming","targetPlatform":"TIKTOK"}'

# Kanban move: change only the status
curl -s -X PATCH http://localhost:8080/api/v1/ideas/<id>/status \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"status":"RECORDING"}'
```

## Followers & analytics

```bash
# Record a follower snapshot (same date overwrites)
curl -s -X POST http://localhost:8080/api/v1/followers \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"snapshotDate":"2026-07-31","followerCount":2450}'

# Dashboard summary with previous-period comparison
curl -s "http://localhost:8080/api/v1/analytics/summary?from=2026-07-01&to=2026-07-31" \
  -H "Authorization: Bearer $TOKEN"

# Other analytics endpoints (same from/to parameters):
#   /analytics/followers /analytics/views /analytics/engagement
#   /analytics/stream-viewers /analytics/categories /analytics/day-of-week
#   /analytics/posting-times /analytics/hashtags /analytics/formats
#   /analytics/videos-vs-streams
```

## TikTok integration

```bash
# Connection status (configured = server has developer app credentials)
curl -s http://localhost:8080/api/v1/tiktok/status -H "Authorization: Bearer $TOKEN"

# Start the OAuth flow: open the returned authorizationUrl in a browser
curl -s http://localhost:8080/api/v1/tiktok/connect -H "Authorization: Bearer $TOKEN"

# Import video stats + today's follower count
curl -s -X POST http://localhost:8080/api/v1/tiktok/sync -H "Authorization: Bearer $TOKEN"
# → {"videosCreated":12,"videosUpdated":6,"followerCount":2450}

# Disconnect and revoke the stored tokens
curl -s -X DELETE http://localhost:8080/api/v1/tiktok -H "Authorization: Bearer $TOKEN"
```

## Data management

```bash
# Load / clear demo data
curl -s -X POST   http://localhost:8080/api/v1/data/demo -H "Authorization: Bearer $TOKEN"
curl -s -X DELETE http://localhost:8080/api/v1/data/demo -H "Authorization: Bearer $TOKEN"

# CSV export
curl -s http://localhost:8080/api/v1/data/export/videos      -H "Authorization: Bearer $TOKEN" -o videos.csv
curl -s http://localhost:8080/api/v1/data/export/livestreams -H "Authorization: Bearer $TOKEN" -o livestreams.csv
```

## Error format

Every error uses the same shape; validation failures add `fieldErrors`:

```json
{
  "timestamp": "2026-07-31T18:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/videos",
  "fieldErrors": { "title": "Title is required", "views": "Views must be zero or positive" }
}
```
