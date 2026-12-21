# ADR-0001: Keep the backend a modular monolith

- Status: Accepted
- Date: 2026-12-21

## Context

Northstar manages tightly-coupled school workflows: enrolment, attendance, fees and the
dashboard all read and write the same student records, often inside one business
transaction (e.g. recording a payment updates an invoice balance).

## Decision

The backend stays a **single deployable Spring Boot application**, organized by domain
package (`student`, `staff`, `guardian`, `academics`, `attendance`, `finance`,
`gradebook`, `communication`, `dashboard`, `security`, `audit`, `shared`) rather than by
technical layer. Each module owns its HTTP contract, DTOs and persistence model.

## Consequences

- One deployable, one transaction boundary, simple operations for a school IT team.
- Cross-module reads go through repositories/services of the owning module — no shared
  tables between modules without an owning service.
- If scale or team boundaries later justify it, modules can be extracted along the
  existing package seams.
- A future multi-tenant (multi-school) design must add a tenant entity before a second
  school is onboarded; this ADR does not preclude that.
