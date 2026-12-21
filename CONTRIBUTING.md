# Contributing

## Layout

- `backend/` — Spring Boot 3.4 API (Java 21, Maven). Domain-organized packages.
- `desktop/` — JavaFX desktop client (Java 21, Maven).
- `src/`, `index.html`, `vite.config.js` — React/Vite browser app.
- `docs/` — gap analysis, ADRs.

## Development

```bash
# Backend (http://localhost:8080) — seeds demo data, H2 console in dev profile
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Frontend (http://localhost:5173) — proxies /api to the backend
npm install && npm run dev
```

Demo logins (dev seed data only): `admin`/`admin123`, `teacher`/`teacher123`,
`finance`/`finance123`, `parent`/`parent123` (family portal, linked to student NS-2401),
`student`/`student123` (family portal, own record only).

## Production-style stack (PostgreSQL + Flyway)

```bash
cp .env.example .env         # fill in credentials (git-ignored, never committed)
docker compose up --build    # Postgres 16 + API (prod profile) + web on :8081
```

The `prod` profile requires `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`,
`NORTHSTAR_TOKEN_SECRET`, `NORTHSTAR_PAYMENTS_WEBHOOK_SECRET`. Flyway owns the schema
(`backend/src/main/resources/db/migration`); Hibernate runs `ddl-auto: validate`.
Dev/test stay on H2 with Hibernate DDL — add a migration AND keep entities in sync when
the schema changes.

## Rules

- All API write endpoints require authorization — see the `@PreAuthorize` matrix in the
  code. Add negative authorization tests (401/403) for any new protected endpoint.
- Never commit secrets. `application-local.yml`, `.env*` are git-ignored.
- Run `npm run lint && npm test -- --run && npm run build` and `mvn -B verify`
  (in `backend/`) before opening a PR. CI enforces all three jobs.
