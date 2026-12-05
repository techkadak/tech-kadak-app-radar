# TechKadak App Radar REST API

## Public Endpoints
- `GET /api/health` — Service & DB status
- `GET /api/catalog` — Full verified catalog with aggregated review scores
- `GET /api/daily-10[?date=YYYY-MM-DD]` — Today's Daily 10 and full archive
- `GET /api/apps/:id/reviews` — App community reviews
- `POST /api/apps/:id/reviews` — Submit or update one review per account
- `POST /api/reviews/:id/helpful` — Upvote review helpfulness
- `POST /api/reviews/:id/report` — Report review to moderation queue
- `POST /api/ai/recommend` — Catalog-grounded AI recommendation proxy
- `POST /api/analytics/event` — Opt-in privacy-respecting analytics event

## Protected Admin Endpoints (`Authorization: Bearer <JWT>`)
- `POST /api/admin/login` — Rate-limited scrypt + optional TOTP login
- `GET /api/admin/metrics` — Dashboard metrics
- `POST /api/admin/apps` / `DELETE /api/admin/apps/:id` — Catalog CRUD
- `POST /api/admin/daily-10/publish` — Publish or schedule Daily 10 collection
- `GET /api/admin/ai-config` / `PUT /api/admin/ai-config` — Encrypted AI config
- `POST /api/admin/ai-config/models` — Auto-discover provider models
- `POST /api/admin/ai-config/test` — Live AI provider connectivity test
- `GET /api/admin/moderation` / `POST /api/admin/moderation/action` — Moderation queue & actions
