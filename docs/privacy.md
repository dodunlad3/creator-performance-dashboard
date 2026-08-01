# Privacy Policy — Creator Performance Dashboard

_Last updated: July 31, 2026_

Creator Performance Dashboard ("the app") is a self-hosted, open-source analytics
dashboard for content creators. Each person runs their own copy of the app on
infrastructure they control; there is no central service operated by the author.

## What data the app handles

- **Account data you create in the app**: email address, display name, and a
  hashed password, stored in your own PostgreSQL database.
- **Content records**: livestreams, videos, content ideas, reviews and follower
  counts that you enter manually.
- **TikTok data (optional)**: if you connect a TikTok account, the app uses
  TikTok's official Display API to read your public videos (title, description,
  duration, view/like/comment/share counts) and your profile's follower count.
  OAuth tokens are stored encrypted (AES-256-GCM) in your database.

## What the app does with it

Imported and entered data is used solely to display your own analytics inside
your own instance. Data is never sold, shared, or transmitted to any third
party. The only outbound requests the app makes are to TikTok's API on your
explicit request (connect, sync).

## Data retention and deletion

All data lives in your database. Disconnecting TikTok revokes and deletes the
stored tokens. Imported videos can be deleted from the app at any time, and
dropping your database removes everything.

## Contact

Questions: open an issue at
https://github.com/dodunlad3/creator-performance-dashboard/issues
