# Data protection & privacy (GDPR / FERPA)

Northstar handles children's personal data, so privacy workflows are product features,
not policy PDFs. This document describes what the system implements and how to operate it.

## Access control & scoping

- Every API call requires a bearer token; authorization is role-based and enforced
  server-side (`@PreAuthorize`), not by hiding UI buttons.
- The family portal (`/api/v1/portal/**`) enforces **row-level scoping**: a parent
  account resolves to a `Guardian` record and can only reach linked students; a student
  account only its own record. Ownership checks live in `PortalService.requireVisible`.
- Optional TOTP MFA (`/api/v1/auth/mfa/*`) protects privileged accounts; recommended
  for all ADMIN/FINANCE users.

## Rights workflows

| Right | Endpoint | Who |
| --- | --- | --- |
| Inspect & export (portability) | `GET /api/v1/students/{id}/export` | ADMIN, or the linked PARENT |
| Erasure | `POST /api/v1/students/{id}/erase` | ADMIN |
| Retention purge (audit) | `POST /api/v1/audit/purge` | ADMIN |

**Erasure is anonymization, not deletion.** Name, email, date of birth, and portal login are
replaced with placeholders (or cleared) and the record is marked `erasedAt`. Financial and attendance history
is retained under the opaque student id and student number, because schools have legal
obligations (tax, safeguarding, enrolment audits) that override erasure for those
records. The erasure itself is written to the audit log.

**Export** produces a JSON bundle: student record, linked guardians, attendance,
enrollments, scores, invoices, and payments. Exports are audit-logged (`EXPORT` action).

## Audit trail & retention

- Every mutating endpoint appends to `audit_log` (actor, role, action, entity, details,
  timestamp). Entries are never updated; the only deletion path is the retention purge.
- Retention window: `school.privacy.retention-years` (default **5**, override via
  `NORTHSTAR_AUDIT_RETENTION_YEARS`). The purge removes entries older than the window
  and records its own `PURGE` entry.
- Run the purge from Settings → Data protection, or via the API. (A scheduled nightly
  purge is a deliberate future enhancement — see the gap analysis follow-ups.)

## Operational checklist (deployment)

- TLS 1.3 termination in front of the API; HSTS enabled (nginx config provided).
- `NORTHSTAR_TOKEN_SECRET` and `NORTHSTAR_PAYMENTS_WEBHOOK_SECRET` from a secrets
  manager — never defaults, never committed.
- Encrypted, access-controlled database backups with tested restore.
- Breach-notification runbook (GDPR 72-hour clock starts at detection).
- Data-processing agreements with any sub-processors (e.g. a future payment gateway).
