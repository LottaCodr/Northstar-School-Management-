# Northstar School Management

A school-management MVP with a **native JavaFX desktop GUI** and a Java REST API. The desktop client is the primary UI; the React/Vite console is retained as an optional browser preview. JavaFX uses sample data when the API is unavailable and syncs student records with the Spring service when it is running.

## Delivered features

- Overview dashboard: enrolment, staff, attendance and fee KPIs; attendance chart; upcoming events; quick actions.
- Student directory: search, active/inactive filter, add-student form, local persistence, API sync, and CSV export.
- Operational workspaces for staff, academics, attendance, fees, calendar, announcements, and settings. The additional workspaces are navigable and include representative data and actions; their full workflows are the next implementation tranche.
- REST API: paginated/searchable student CRUD, attendance register with daily summary and idempotent student/day upsert, fee payment creation/listing, and dashboard aggregates.
- H2 in-memory development database with seed data, request validation, consistent error responses, and CORS configurable via `school.cors.allowed-origin`.

## Stack

- **Primary GUI:** Java 21 + JavaFX controls/charts (native desktop; no HTML or Swing).
- **Optional browser preview:** React, Vite, JavaScript, Lucide icons, responsive CSS.
- **Backend:** Java 21, Spring Boot 3.4, Spring MVC, Spring Data JPA, Bean Validation.
- **Development persistence:** H2 (demo seed data). **Production:** PostgreSQL with Flyway-managed migrations (`prod` profile; `docker compose up --build` runs the full stack).

## Run

Primary GUI (JDK 21 and Maven 3.9+):

```bash
cd desktop && mvn javafx:run
```

Run the backend in a second terminal first for live student synchronization. The JavaFX client uses local demo records if it cannot reach the API.

Optional browser preview (Node 20+):

```bash
npm install
npm run dev
```

Open the Vite URL shown in the terminal. It proxies `/api/*` to `http://127.0.0.1:8080` when the backend is running.

Backend (Java 21 and Maven):

```bash
cd backend
mvn spring-boot:run
```

The API listens on port 8080. H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:northstar`, user `sa`, blank password).

### API quick reference

- `GET /api/v1/dashboard`
- `GET /api/v1/students?q=olivia&page=0&size=20`
- `POST /api/v1/students`
- `GET /api/v1/students/{uuid}` · `PUT /api/v1/students/{uuid}` · `DELETE /api/v1/students/{uuid}`
- `GET /api/v1/attendance?date=2026-12-21`
- `GET /api/v1/attendance/summary?date=2026-12-21`
- `POST /api/v1/attendance?date=2026-12-21`
- `GET /api/v1/payments` · `POST /api/v1/payments`
- `GET /api/v1/birthdays/upcoming?days=14` (staff roles) · `POST /api/v1/birthdays/run` (admin)

Example student create:

```json
{"studentNumber":"NS-2501","firstName":"Jordan","lastName":"Lee","email":"jordan.lee@northstar.edu","grade":"Grade 8","className":"8A · Blue"}
```

## Architecture

This is a **modular monolith**, organized by school domain (`student`, `attendance`, `finance`, `dashboard`) rather than by technical layer alone. Each module owns its HTTP contract and persistence model; DTOs keep database entities off the wire, and versioned REST routes keep future clients/backward-compatible changes manageable. The student application service owns enrollment rules and transactions. This makes a school deployment easy to operate while keeping domain seams clear enough to extract only if scale or team boundaries later justify it.

**Code-review decision I would defend:** keep the first release a modular monolith instead of splitting student, attendance, and finance into microservices. A school workflow commonly reads and updates these records together; one deployable and one transaction boundary reduce operational burden and avoid distributed consistency problems. Module boundaries still enforce separation without paying for a service mesh prematurely.

## Production hardening status

Delivered: JWT authentication with role-based authorization (ADMIN/TEACHER/FINANCE/PARENT/STUDENT), optional TOTP MFA, append-only audit trail, GDPR export/erasure/retention workflows, parent & student portals with row-level scoping, timetabling with conflict detection, payment-gateway checkout with signed webhooks (mock gateway included), PostgreSQL + Flyway for the `prod` profile, CI with backend/frontend/desktop jobs, and Docker packaging.

Still open before real student data: tenant/school isolation, encrypted backups, rate limits, MFA enforcement policy for privileged roles, observability stack, and a real payment processor adapter (see `docs/PAYMENTS.md`).

## My role

**Product-minded full-stack engineer and solution architect** for this delivery: shaped the MVP boundaries, built the admin frontend and Java API foundations, and documented the deployment and security gaps rather than presenting a demo as production-complete.
