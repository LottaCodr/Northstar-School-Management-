# Northstar School Management — Gap Analysis & Missing Pieces

> Critical review of the repository as imported (31 files), cross-referenced with current SIS
> (Student Information System) feature benchmarks and GDPR/FERPA + Spring Boot production
> hardening guidance. Date: 2026-12-21.

---

## 1. Executive summary

The repository is a **well-presented UI demo with a thin API skeleton**, not yet a school
management system. Of the three deliverables:

| Component | State | Reality check |
|---|---|---|
| React/Vite frontend | Looks feature-rich | **Only the Students screen talks to the API.** Staff, Academics, Attendance, Fees, Calendar, Announcements and Settings render hardcoded mock data. |
| Spring Boot backend | Clean modular structure | **4 endpoints groups** (students, attendance, payments, dashboard). No auth, no tests, H2 in-memory only. |
| JavaFX desktop | Polished shell | **Only student list + create are wired to the API.** Attendance/Finance workspaces show info dialogs. |

The gaps below are grouped by severity. Items marked 🔴 are **blockers for any real-school
pilot**; 🟠 are required for a credible v1; 🟡 are maturity/scale items.

---

## 2. 🔴 Critical — security, privacy & compliance (minors' data)

The system stores children's PII (names, emails, attendance, fee status). Research on
FERPA (US) and GDPR (EU) requirements for student data makes the following non-negotiable:

### 2.1 No authentication or authorization — anywhere
- The API is **fully open**: `POST /api/v1/students`, `DELETE /api/v1/students/{id}`,
  `POST /api/v1/payments` are callable by anyone who can reach port 8080.
- No user accounts, no roles. A school system needs RBAC at minimum:
  **admin / teacher / finance / parent / student**, with row-level scoping
  ("teachers see only their classes; parents see only their children").
- No Spring Security dependency in `backend/pom.xml` at all.
- Frontend hardcodes a logged-in persona ("Sarah Collins, School administrator") with no login flow.

### 2.2 H2 console enabled, blank password
`backend/src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    username: sa
    password:            # blank
  h2:
    console:
      enabled: true      # served at /h2-console with NO auth
```
Spring's own docs state the H2 console "must not be enabled in production" — it is a full
SQL console in the browser. This must be moved to a `dev` profile (`application-dev.yml`).

### 2.3 No audit trail
FERPA requires schools to maintain a record of who accessed/disclosed education records;
GDPR expects accountability logs. There is **no audit logging of reads or writes** —
no `created_by`/`updated_by`, no access log table, no login events. Guidance calls for a
dedicated, tamper-resistant audit table (user, action, record, timestamp, IP) retained
~3–5 years.

### 2.4 No data-protection lifecycle (GDPR/FERPA rights)
- **Right to inspect/export**: only a client-side CSV of the students table exists; no
  per-student export of everything held about them.
- **Right to amend**: student update exists; no workflow to record requests/outcomes.
- **Right to erasure / retention**: `DELETE` removes the student row but there is no
  retention policy, no anonymization, and attendance/payment rows referencing the student
  are left behind (no cascade strategy — see 4.3).
- **Consent & disclosure logging**: absent entirely.
- **Breach response**: GDPR's 72-hour supervisory-authority notification presupposes
  detection capability (monitoring/alerting) that doesn't exist here.
- No Data Processing Agreement considerations, no sub-processor story (email/SMS/payments
  vendors will all touch student data).

### 2.5 Transport & storage protection
- No TLS config, no HSTS/security headers, no plan for encryption at rest. Baseline is
  TLS 1.3 in transit + AES-256 at rest (incl. backups), with keys in a secrets manager —
  never in the repo.
- Student PII appears in URLs only as UUIDs (good), but the **error handler** catches
  `Exception` and returns a generic 500 **without logging anything** — failures are
  invisible, which also breaks breach detection.

### 2.6 Secrets/config hygiene
- `school.cors.allowed-origin` has a hardcoded localhost default; fine for dev, but there
  is no environment-variable override documented, no profiles, and no `.gitignore` (see 5.1)
  to keep future secret-bearing files out of git.

---

## 3. 🔴 Critical — missing core domains

Compared against standard SIS feature checklists (admissions → attendance → gradebook →
billing → portals → reporting), the implemented surface covers maybe **15%** of a school’s
needs. Entirely absent:

### 3.1 People
- **Staff/Teacher entity** — the Staff screen is mock data; there is no staff model,
  no subject assignments, no HR basics (leave, contracts).
- **Guardian/Parent entity** — no way to link parents to students, record contacts,
  or give families a portal. Attendance absence alerts ("Family notified" note exists in
  seed data) have nowhere to go.

### 3.2 Academics
- **Course/Subject/Class entities** — "Grade 8 · 8A · Blue" is a free-text string on the
  student record. No class roster, no subject catalogue, no teacher-class assignment.
- **Enrollment model** — no academic year/term entities, no enrollment history, no
  promotion/repeat-year handling. Status enum (ACTIVE/INACTIVE/GRADUATED) can't express
  "transferred", "suspended", "alumni".
- **Gradebook / assessments / report cards** — nothing. No exams, no marks, no GPA,
  no transcript or report-card generation (the UI even teases "Term reports are due soon").
- **Timetable/scheduling** — no periods, rooms, or conflict checking.

### 3.3 Attendance (partially built)
- ✅ Student/day upsert with unique constraint is a good foundation.
- ❌ **No bulk/class register endpoint** — a teacher can't submit "all of 8A present except
  these two" in one call; the UI's "By class" tab is fake.
- ❌ No date-range queries (weekly/monthly register), no per-student attendance history
  or chronic-absenteeism flag, no absence→guardian notification hook.
- ❌ No validation on `date`: attendance can be marked for **future dates** or years in the
  past. `AttendanceController.mark` accepts any `LocalDate`.
- ❌ N+1 query: `list()` does `students.findById(...)` per record.

### 3.4 Finance (partially built)
- ❌ **Payments exist without charges.** There is no Invoice/FeeItem/FeeStructure model,
  so the system cannot answer the most basic finance question: *"what does this student
  owe?"* The UI shows "Fee status: Paid/Pending/Overdue" but that value is fabricated in
  the frontend (`paid:'Pending'` hardcoded in `fromApi`).
- ❌ No balances, no installments/payment plans, no discounts/scholarships, no refunds
  workflow (status enum has REFUNDED but no endpoint), no receipt PDF, no payment-gateway
  integration (README admits this), no reconciliation/export for the bursar.
- ❌ `PaymentController.list()` returns top-100 unpaginated with an N+1 name lookup.
- ❌ `DashboardController` sums **only the latest 100 payments** as "payments collected" —
  a materially wrong aggregate once the school has real volume.

### 3.5 Communication & calendar
- **Announcements**: UI is mock; no backend entity, no audience targeting
  (class/grade/all-school), no delivery channel (email/SMS/push), no scheduling.
- **Calendar/Events**: mock only; no events entity, no term dates, no exam schedule.
- **Notifications**: none. The bell icon says "You're all caught up" permanently.

### 3.6 Admissions
- No application/admissions pipeline (inquiry → application → offer → enrollment), which
  tops most SIS requirement lists.

### 3.7 Multi-tenancy
- The UI has a school switcher ("Northstar Academy ⌄"), but the data model has **no
  school/tenant entity**. If this is ever offered to more than one school, tenant isolation
  must be designed in now — retrofitting it is notoriously painful.

---

## 4. 🔴/🟠 Engineering quality gaps

### 4.1 Zero automated tests
- `spring-boot-starter-test` is on the classpath but `find` returns **no test directory at
  all** — no unit, repository (`@DataJpaTest`), or API (`@WebMvcTest`/`@SpringBootTest`) tests.
- No frontend tests (no Vitest/Testing Library), no desktop tests.
- For a system that will hold children's records and money, regression tests (especially
  authorization and validation tests) are table stakes. Spring Boot guidance explicitly
  recommends **negative authorization tests** (401 anonymous, 403 wrong role, cross-tenant
  invisibility) once security lands.

### 4.2 Persistence: H2 in-memory only, no migrations
- `jdbc:h2:mem:northstar` — **all data vanishes on restart**. No PostgreSQL profile.
- `ddl-auto: update` with no Flyway/Liquibase. Production baseline is `ddl-auto: validate`
  + Flyway owning the schema; `update` silently drifts the schema and can destroy data.
- No seed/fixture strategy beyond one `CommandLineRunner` demo block.

### 4.3 Data-model integrity
- `AttendanceRecord.studentId` and `Payment.studentId` are **bare UUID columns with no
  `@ManyToOne` foreign key** to `students`. Orphaned records are possible; deletes don't
  cascade or restrict; joins have to be emulated in Java (hence the N+1 lookups).
- No `updatedAt` on any entity; `createdAt` only on Student.
- `Payment.currency` defaults to hardcoded `"NGN"` — fine for one school, but the fee
  model (3.4) should own currency per school.

### 4.4 API design gaps
- No OpenAPI/Swagger documentation (add `springdoc-openapi`); the README's endpoint list is
  the only contract, and it will drift.
- No pagination on payments; attendance returns unbounded lists for a day.
- No idempotency keys on payment creation (only a receipt-number unique check).
- No rate limiting / brute-force protection (matters once auth exists).
- No API versioning strategy beyond the `/v1` prefix (fine) — but no deprecation policy.
- Error handler swallows stack traces (no logger) and leaks nothing to logs; add structured
  logging with a trace id returned to the client.

### 4.5 Frontend reality vs. appearance
- `src/main.jsx` is a **single 26 KB component file** with minified-style formatting —
  unmaintainable as-is; needs splitting into modules/screens/components.
- **All dashboard numbers are hardcoded** ("1,284 students", "94.8%", "₦8.42m", the 28-bar
  attendance chart, the "Dec 21 – 25" date pill, "MONDAY, DECEMBER 21, 2026"). The Overview
  never calls `GET /api/v1/dashboard`, which exists and is unused by the web UI.
- Only `GET/POST /students` is wired. Attendance marking, payments, events, announcements —
  every other button fires a toast ("Payment form ready") instead of an API call.
- Student fee status is invented client-side (`paid:'Pending'` for every API student).
- No router (page state in `useState` — no deep links, no back-button support), no data
  layer (React Query/SWR), no loading skeletons, no error states (API failure is silently
  swallowed: `.catch(()=>{})`), no optimistic-locking strategy; `localStorage` silently
  shadows the server.
- Dependencies pinned to `"latest"` for react/vite/plugin-react — non-reproducible; the
  lockfile helps but the manifest shouldn't say `latest`. No ESLint/Prettier/TypeScript.
- Accessibility: icon-only buttons lack aria-labels in places, no focus management in the
  modal, no keyboard nav work; no i18n (currency/date formats hardcoded).
- The CSV export is client-side only and vulnerable to formula injection if a name starts
  with `=`, `+`, `-`, `@`.

### 4.6 Desktop app gaps
- Same story: only Students is live. "Take attendance" shows a table with a **"Mark
  attendance" button that opens an info dialog**; Finance's refresh button says "Use GET
  /api/v1/payments" instead of doing it.
- CSV export writes to the **process working directory** — wherever the app happened to
  launch; should use a `FileChooser`.
- No packaging (`jpackage`/installer), no auto-update, no crash reporting.
- API base URL via `-Dnorthstar.api` system property is undocumented in the root README.
- Duplicate data source: desktop keeps its own sample list separate from the frontend's
  mock list — three sources of "truth" (web mock, desktop mock, API seed) that disagree.

### 4.7 Configuration mismatches worth fixing now
- `vite.config.js` proxies `/api` → `http://127.0.0.1:8080` and README documents the same,
  but nothing on the backend serves the built SPA — no static hosting story, so "full-stack
  dev" always needs two processes and the CORS mapping.
- Desktop README's `javafx.args` syntax (`-Dnorthstar.api=...` inside `javafx.args`) is
  dubious — JVM system properties must precede the main class (`-D` via `JAVA_TOOL_OPTIONS`
  or plugin config); worth verifying.

---

## 5. 🟠 Operations, delivery & repo hygiene

### 5.1 No `.gitignore`
Nothing excludes `node_modules/`, `target/`, `dist/`, `.idea/`, `*.log`, H2 files, or the
desktop CSV export. The first `npm install` run risks committing thousands of files.

### 5.2 No CI/CD
No `.github/workflows` — no build, test, or lint gate on PRs; no dependency/CVE scanning
(Dependabot/Renovate, OWASP dependency-check, Trivy); no SBOM generation. Spring Boot
guidance treats an unscanned dependency tree as a security exposure.

### 5.3 No deployment artifacts
- No `Dockerfile` (backend or frontend), no `docker-compose.yml` (backend + Postgres +
  frontend), no Kubernetes/Helm or PaaS configs.
- No actuator hardening for deployment: currently `health,info` only (good default), but
  no separate management port, no `show-details` policy, no graceful shutdown
  (`server.shutdown: graceful`), no structured JSON logging.
- No environment/profile matrix documented (dev/staging/prod), no `application-prod.yml`.

### 5.4 Missing project files
- No `LICENSE`.
- No `CONTRIBUTING.md`, no issue/PR templates.
- No architecture diagram or ADRs (the README has a good "modular monolith" rationale —
  capture it as ADR-0001).
- Root README documents the API but not environment variables, profiles, or how to run
  everything together.

### 5.5 Observability
- No metrics (Micrometer/Prometheus), no tracing, no log config, no health indicators for
  the frontend. Actuator is present but unused operationally.

---

## 6. 🟡 Product/UX gaps for a real school

- **Portals**: no parent portal, no student portal, no teacher grade-entry view — three of
  the most-requested SIS features.
- **Admissions & documents**: no file uploads (birth certificates, transcripts), no document
  management.
- **Behavior/discipline**, **health records**, **transport/bus**, **library**, **cafeteria**
  — common modules; the nav teases none of them, which is fine, but the roadmap should say so.
- **Reporting**: no scheduled/exportable reports (attendance letters, fee defaulter lists,
  government/statutory reporting).
- **Bulk operations**: CSV import of students (only export exists), bulk attendance, bulk
  invoicing.
- **Search**: topbar "Search anything ⌘K" only filters the local student array.
- **i18n/localization**: currency hardcoded to ₦/NGN; dates hardcoded; no language support.

---

## 7. Suggested roadmap (priority order)

**Phase 0 — Safety net (1–2 days)**
1. Add `.gitignore`, `LICENSE`, CI workflow (build + test both Maven modules and the Vite app).
2. Move H2 console + demo data to a `dev` profile; add `application-prod.yml` skeleton.
3. Write the first backend tests: student CRUD, attendance upsert idempotency, payment
   conflict — plus validation/error-shape tests.

**Phase 1 — Security & data foundation (1–2 weeks)**
4. Spring Security with JWT/OIDC login, RBAC roles, method-level `@PreAuthorize`, and
   negative authorization tests.
5. PostgreSQL + Flyway; real FK relationships (attendance/payments → students);
   `ddl-auto: validate`.
6. Audit log table (who viewed/changed what, when) + structured logging with trace ids.
7. Fix the wrong aggregates (dashboard sum), N+1 queries, unpaginated payments.
8. OpenAPI docs (`springdoc-openapi`).

**Phase 2 — Core SIS domains (3–6 weeks)**
9. Staff, Guardian, AcademicYear/Term, Class/Subject, Enrollment entities + APIs.
10. Invoice/FeeStructure model → real balances, fee status, receipt PDFs.
11. Bulk class attendance register endpoint; date-range reports; absence notifications
    (email provider behind an interface, DPA in place).
12. Announcements + events/calendar backend; notification fan-out.

**Phase 3 — Compliance & production (2–4 weeks)**
13. GDPR/FERPA workflows: per-student data export, amendment requests, retention/erasure
    jobs, disclosure log; TLS + at-rest encryption; secrets management; breach-runbook.
14. Docker images, compose/stack, graceful shutdown, management port, Prometheus metrics,
    CI security scanning + SBOM.
15. Frontend rebuild: split `main.jsx`, router, React Query, real wiring for every screen,
    remove all hardcoded KPIs, ESLint/TS migration, a11y pass.

**Phase 4 — Growth**
16. Portals (parent/student/teacher), admissions pipeline, gradebook & report cards,
    timetable, multi-tenancy decision (build in before the second school signs).

---

## 8. What’s genuinely good (keep these)

- Clean **modular-monolith package layout** by domain (`student`, `attendance`, `finance`,
  `dashboard`) with DTOs keeping entities off the wire.
- **Idempotent attendance upsert** via `(student_id, date)` unique constraint.
- Consistent error contract (`ApiError` with field-level validation errors).
- Sensible defaults already present: `open-in-view: false`, actuator limited to
  `health,info`, Bean Validation on all write endpoints, UUID opaque identifiers (no PII
  in URLs).
- A README that is honest about being an MVP — rare and commendable.

---

### Sources consulted
- SIS feature checklists: schezy.com "Student Information System for Schools 2026",
  studentinformationsystem.in "SIS Buyer's Guide 2026", panoramaed.com "Choosing a Student
  Information System", wtt-solutions.com "SIS Guide", learns.site school-management checklist.
- Compliance: ofashandfire.com "FERPA Compliance in EdTech" & "FERPA-Compliant LMS
  Architecture", openeducat.org FERPA guide, devriazul "Protecting Student Data Under GDPR
  and FERPA", hireplicity.com FERPA checklist (GDPR as the stricter superset for dual
  US/EU deployments).
- Spring Boot production hardening: codefarm.in "Production Hardening", safeguard.sh
  "Spring Boot Security Best Practices 2026" and "H2 console in production", learnhubly.com
  Spring Boot security checklist.

---

## Follow-up tranche (implemented after the critical fixes)

The "future work" items called out during the critical-fix round have since been delivered:

| Gap (as originally logged) | Resolution |
| --- | --- |
| PostgreSQL + Flyway before real data | `prod` profile runs PostgreSQL with Flyway-owned schema (`db/migration/V1__init.sql`) and `ddl-auto: validate`; `docker-compose.yml` boots db+api+web. Dev/test stay on H2 by design. |
| Parent portal | `/api/v1/portal/**` — parents see only linked children (attendance, grades, fees); guardian↔login binding via `Guardian.username`. |
| Student portal | Same portal surface, `Student.username` binding; student accounts see only their own record. |
| Timetabling | `timetable_entries` + `/api/v1/timetable`: weekly periods per class with class/teacher overlap rejection (409), admin-managed. |
| Payment gateway | `PaymentGateway` abstraction + mock gateway; signed webhooks (HMAC), idempotent reconciliation, parent-scoped checkout. See `docs/PAYMENTS.md`. |
| Retention/erasure (GDPR) | `GET /students/{id}/export` (admin or linked parent), `POST /students/{id}/erase` (anonymization), `POST /audit/purge` (retention window, self-auditing). See `docs/PRIVACY.md`. |
| MFA for admins | TOTP (RFC 6238, JDK crypto): setup/enable/disable + two-step login with 5-minute challenge tokens. Available to all roles; recommended for ADMIN/FINANCE. |

Remaining, deliberately deferred: tenant/school isolation, rate limiting, scheduled
nightly retention purge (manual admin trigger today), MFA *enforcement* policy,
observability stack, and a production payment-provider adapter.
