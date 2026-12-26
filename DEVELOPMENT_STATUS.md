# Development status (2026-12-26)
Current phase: Phases 1-10 largely written; login rate limiting and global error hardening added. NO Spring/Maven build or end-to-end run yet.
33 frontend tests pass (including Marketplace X-API-Key guidance); Java limiter logic checks pass; `docs/security/checklist.md` updated.
Written: frontend session and protected routes; Java auth module (register, login with Redis rate limiting, refresh rotation with reuse revocation, logout, me), JWT roles, full safe error format (API, validation, malformed, 405, 404, 403, generic 500).
Verified: SecureTokens (2 JUnit tests passed); all Java files parse; 13 frontend tests (session, role routes); build and width checks rerun. Earlier: SQL migrations on PostgreSQL 16, build and width checks.
NOT verified: Spring compilation, AuthService/controller behaviour, entity/schema validation, Docker (Maven Central blocked).
Pending: auth integration tests, login rate limiting,  remove-member and change-role (not in the brief routes).
JWT_SECRET must be replaced with 32+ random characters or the backend refuses to start.
User preference: run every test possible here and fix errors without asking them to run it.
Commands: frontend/: npm test, npm run build. SQL: migrations then backend/src/test/sql/schema_test.sql.

## Tools in the Claude workspace
- Java: openjdk version "21.0.13.1" 2026-11-17
- Maven: not available
- Node: v22.24.0
- npm: 10.9.9
- Docker: not available
- PostgreSQL: not available
- Redis: not available

Organizations added: create, list, view, rename, add member; settings page (13 frontend tests; 5 pages checked at 3 widths).
Phase 3 IN PROGRESS: V3 catalog migration and gateway/UpstreamUrlValidator done and tested (7 JUnit, both SQL test files pass). Validator is not yet called by any code; connection pinning and redirect blocking belong to the forwarder (Phase 6).
Catalog backend written (never compiled with Spring): CRUD with soft delete, versions, endpoints, publish/unpublish, admin approval; edits to a published API return it to review. 9 JUnit tests pass (tokens, URL guard, status rules).
Catalog gaps: tags, OpenAPI import, plans (Phase 5), audit log, admin account seeding, demo-api allowlist in Compose.
Provider "My APIs" page done (14 frontend tests; browser result recorded in the log). Public categories endpoint written, not compiled.
OpenAPI import added: parser tested (11 JUnit total), V4 migration passes on PostgreSQL, upload control built (tested in Forms.test.tsx). Validation is structural, not full schema validation. Stored document has no read endpoint yet (needed for the Phase 4 documentation viewer).
Phase 4 written: public marketplace list (search, category, newest/name sort, paging) and detail pages. List SQL passes 4 checks (backend/src/test/sql/marketplace_test.sh); 15 frontend tests; width checks pass. Java controller never compiled.
Phase 4 gaps: pricing filter and plan display (Phase 5), popularity sort (needs subscriptions), reviews/ratings, request/response schema viewer, featured endpoint.
Phase 5 written: plans, subscribe, cancel, create/list/revoke keys (hash only), pages. V5 migration passes and all Java text-block SQL prepares against PostgreSQL; 16 frontend tests. Java never compiled. See the DOCX for the latest width check.
Phase 5 gaps: key expiry input, last-used display (gateway sets it), dedicated consumer overview, V5 constraint tests, plan edit/delete, default plans.
Phase 6 IN PROGRESS. Verified: atomic quota SQL (200 concurrent, exactly 50 accepted at limit 50), Redis token bucket (100 concurrent, 10 allowed at limit 10), QuotaPeriod (2 JUnit), demo-api compiled and answered by curl. These were tested standalone, not through a gateway.
Gateway written: GatewayController, Forwarder (pinned address, no redirects, limits, timeout), EndpointPath, usage logging. Forwarder and path matching pass 6 JUnit tests; all Java SQL prepares against V1-V6. Controller never compiled or run; no end-to-end request has happened.
Known gaps: upstream credentials, custom header allowlist, quota headers, gateway tests for 401/403/429/502/504, forwarder TLS untested, DNS time not covered by timeout.
Added: admin seeding from ADMIN_EMAIL/ADMIN_PASSWORD (not compiled), admin API approval page (17 frontend tests), scripts/e2e.py (syntax only), .github/workflows/ci.yml (YAML parse only; never run).
Phase 7 started at the user's instruction, before the gateway is verified end to end. Analytics query tested on PostgreSQL (totals, date range, isolation; run backend/src/test/sql/analytics_test.sh); dashboards built and tested with simulated data; AnalyticsController never compiled.
Phase 7 gaps: live data check. Rejected requests without a valid key are not logged. No seed data.
Added admin platform counts, categories, subscriber count and plan distribution (SQL checks and frontend tests pass).
Phase 7: paged request history and usage/performance endpoints added; history/performance isolation check passed (backend/src/test/sql/history_test.psql).
Phase 8 written: V7 triggers create notifications (subscription, subscriber, key created/revoked, approval, 80% and 100% quota) and simulated invoices; tested on PostgreSQL. Notifications page and demo invoices tested with simulated data (23 frontend tests). NotificationController never compiled.
Design change: notifications use database triggers instead of application events.
Phase 8 gaps: expiry reminders and renewal invoices (need a scheduler), usage-based billing, admin notifications.
Phase 9 written (2026-12-26): user suspend/restore (ends refresh sessions, admins protected), organization list, API suspension, categories, audit logs. V8 and admin_test.sql pass; admin page tested with simulated data. AdminController never compiled. 24 frontend tests.
Phase 9 gaps: subscription monitoring, gateway error view beyond analytics, platform settings; a suspended user keeps an access token for up to 15 minutes.
Phase 10: API explorer console built (gateway paths only, key masked, not stored); empty menu items Plans, Subscribers and admin Settings removed (plans live in My APIs, subscriber figures in Analytics). 28 frontend tests.
Phase 10 pages written: features, pricing, help, read-only profile. Remaining: profile editing, platform settings, dark theme (optional), live check of every workflow.
Full check 2026-12-26: fixed cached data surviving a new login (no dedicated test); added admin subscription monitoring (page loads checked, Java not compiled). All runnable checks pass. Maven Central still unreachable.
Unbuilt requirements: platform settings, API tags, reviews/ratings, featured APIs, expiry reminders/renewal invoices, upstream credentials, seed data, backend integration tests, pricing filter, popularity sort.
## Session checkpoint (2026-12-26)
- Current phase: Phases 1–10 largely written; security hardening, profile editing, API key expiry, and OpenAPI documentation viewer completed.
- Environment here: Java 26.0.1 (`javac`), Node v24.18.0, npm 11.16.0, Python 3.14.6, PostgreSQL 18 `psql.exe` present (no service running); `mvn`, `docker`, and `redis-server` not available.
- Completed in this checkpoint:
  - Added atomic Redis login rate-limiting script `backend/src/main/resources/redis/login_rate_limit.lua`, pure-Java `LoginRateLimiter.java` (hashed account+IP and IP keys, 5/account+IP and 20/IP per 300s, fail closed), and `LoginRateLimiterTest.java`.
  - Wired `LoginRateLimiter` into `AuthController.java` (`429` when limited, `503` if Redis is down, account counter reset on successful login).
  - Hardened `ErrorHandler.java` to safely format malformed request, type-mismatch, missing-param, 405, 404, 403, and generic 500 errors without leaking stack traces.
  - Removed unused `UUID` import from `AnalyticsController.java`.
  - Updated stale `"Gateway calls aren't available yet."` copy on `frontend/src/pages/Marketplace.tsx` and added a test in `Marketplace.test.tsx`.
  - Added profile editing (`PATCH /api/v1/auth/me`) and password change (`POST /api/v1/auth/password`, revoking all refresh tokens) in `AuthService.java`, `AuthController.java`, `SecurityConfig.java`, `frontend/src/session.ts`, `frontend/src/pages/Profile.tsx`, and `Info.test.tsx`.
  - Added optional API key expiry input and `Expires` / `Last used` / `Expired` display in `AccessController.java`, `frontend/src/pages/Access.tsx`, and `Access.test.tsx`.
  - Added public OpenAPI documentation read endpoint (`GET /api/v1/marketplace/apis/{id}/documentation`) in `MarketplaceController.java` and safe JSON/YAML documentation + schema viewer in `frontend/src/pages/ApiDocs.tsx` (wired into `Marketplace.tsx`, tested in `ApiDocs.test.tsx`, documented in `docs/api/contracts.md`).
  - Updated `docs/security/checklist.md`.
- Tests run:
  - Pure Java compile + `LoginRateLimiter` & `SecureTokens` logic assertions: PASSED.
  - Spring syntax check on edited controllers/services: only missing Spring/Jakarta/SLF4J dependency errors (Maven unavailable).
  - Frontend: `npm test` (**16 files, 37/37 passed**) + `npm run build` (`tsc --noEmit && vite build`, **622ms**, passed).
- Not verified yet: Spring/Maven compilation, Redis Lua runtime check for `login_rate_limit.lua`, end-to-end Docker Compose + `scripts/e2e.py`.
## Next action
Get a real Maven/Spring build (via GitHub Actions or installing Maven/Docker) and run `scripts/e2e.py`. Next unbuilt features: platform settings, API tags, reviews/ratings, pricing filter, popularity sort, featured APIs, and seed data.
