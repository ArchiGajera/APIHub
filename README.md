# APIHub
One Platform. Every API. Infinite Possibilities.

An API marketplace and gateway: providers publish APIs, consumers subscribe and call them with API keys.

**Status:** frontend and building blocks are tested; the Spring backend has not yet been built or run. See DEVELOPMENT_STATUS.md.

## Stack
React, TypeScript, Vite, Tailwind; Java 21, Spring Boot; PostgreSQL, Redis; Docker Compose.

## Layout
`frontend/` web app, `backend/` API and gateway, `demo-api/` sample Weather API, `scripts/` end-to-end check, `docs/` design.

## Run
1. Copy `.env.example` to `.env`; set POSTGRES_PASSWORD, JWT_SECRET (32+ characters), ADMIN_EMAIL, ADMIN_PASSWORD (12+).
2. `docker compose up --build`
3. In `frontend/`: `npm ci`, then `npm run dev`, and open http://localhost:5173.

## Test
- Frontend: `npm test` and `npm run build` in `frontend/`.
- Backend: `mvn verify` in `backend/`.
- End to end: `python3 scripts/e2e.py` with ADMIN_EMAIL and ADMIN_PASSWORD set in the shell.

## Demo flow
Provider adds an API with base URL `http://demo-api:9000`, adds endpoints and a plan, and submits it. Admin approves. Consumer subscribes, creates a key and calls `/gateway/{slug}/v1/weather/current?city=Ahmedabad` with `X-API-Key`.

## Not built yet
Most admin pages, ratings, upstream credentials, login rate limiting.
