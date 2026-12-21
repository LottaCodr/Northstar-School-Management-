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
`finance`/`finance123`.

## Rules

- All API write endpoints require authorization — see the `@PreAuthorize` matrix in the
  code. Add negative authorization tests (401/403) for any new protected endpoint.
- Never commit secrets. `application-local.yml`, `.env*` are git-ignored.
- Run `npm run lint && npm test -- --run && npm run build` and `mvn -B verify`
  (in `backend/`) before opening a PR. CI enforces all three jobs.
- Database schema is currently managed by Hibernate (`ddl-auto: update`) while the data
  layer uses H2 demo data. PostgreSQL + Flyway is a planned migration (see README).
