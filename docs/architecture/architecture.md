# Architecture
Modular monolith. Browser (React SPA) -> Spring Boot -> PostgreSQL (source of truth) and Redis (rate limits). Gateway -> upstream API (demo-api locally).

Backend packages (com.apihub): common, config, security, auth, user, organization, api (catalog, versions, docs), marketplace, subscription (plans), apikey, gateway, analytics, billing, notification, admin (audit).
Dependency rule: controller -> service -> repository. Modules call each other's services, never repositories. Notifications and audit listen to events, avoiding cycles.

## Gateway pipeline (/gateway/{apiSlug}/{version}/{path})
1. Correlation ID. 2. Hash X-API-Key, look up: 401. 3. API published and endpoint registered: 404. 4. Key belongs to this API, subscription active: 403. 5. Redis token bucket (atomic Lua): 429. 6. Quota: single conditional UPDATE on usage_counters (used < quota): 429. 7. Resolve and validate upstream IP. 8. Forward: 502/504. 9. Log metadata. 10. Respond.
Quota counts every request that passes step 6, including upstream failures. Period = subscription month from its start date. If Redis is down, reject (fail closed).

## Auth
Short-lived JWT access token held in memory; rotating refresh token, hashed in DB, in an HttpOnly SameSite=Strict cookie. Origin check on refresh and logout.
Roles: ADMIN, PROVIDER, CONSUMER (a user may hold both of the last two).

## Frontend and responsiveness (required on every page)
React, TypeScript, Vite, Tailwind, mobile-first. Test widths: 360, 768, 1280 px.
- Sidebar becomes a drawer below 1024 px.
- Tables become stacked cards below 768 px.
- Metric cards: 1, 2, then 4 columns. Charts fill their container.
- Modals go full screen on phones. Touch targets at least 44 px. No page-level horizontal scroll.
