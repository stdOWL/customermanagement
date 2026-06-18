# AI Usage

How AI (Claude) was used to build this service.

## Setup & Research

1. Researched Spring Boot 3 + Kotlin best practices, focused on project structure.
2. Researched async/event-loop in Spring Boot 3 + Kotlin: coroutines/suspend functions, how the Kotlin compiler transforms a suspend function into a state machine, with before/after compiled examples.
3. Researched R2DBC (reactive relational database connectivity).
4. Created the project via Spring Initializr, added dependencies, then pasted `build.gradle` into Claude to cross-check the selected dependencies against the required functionality (validation, etc.) and confirm nothing was missing or wrong.
5. Created the project via Spring Initializr and attached the requirements PDF to give Claude full context.

## Phase 1 — Authentication & Login

**Asked for:** login-only auth (no registration), roles `USER` + `ADMIN`, on the reactive stack, using a `users` table, with unit tests and coverage.

**Decisions**

| Choice | Picked |
|---|---|
| Auth mechanism | JWT bearer (HS256) |
| Accounts | DB-seeded `users` table |
| Revocation | Deferred |

**Built**

- `users` table + `AppUser` / `Role` + R2DBC coroutine repository
- JWT minting + reactive resource-server security (role-based)
- `POST /api/auth/login`, `GET /api/me`, `GET /api/admin/ping` (ADMIN-only)
- Seeded `admin` / `admin123` and `user` / `user123`
- Swagger UI / OpenAPI docs (`/swagger-ui.html`, `/v3/api-docs`) with a JWT **Authorize** button
- Postman collection + environment (`postman/`) with tests, organized into Auth / User / Admin / Docs folders
- Per-IP rate limiting (token bucket) as a filter ahead of security: strict on `/api/auth/**`, looser elsewhere; returns 429 + `Retry-After`. Pluggable backend — in-memory locally, **Redis** in prod (`ratelimit.backend`)

**Process:** clarify → implement → test → AI adversarial self-review → fix → re-verify.

**Review fixes:** removed committed JWT secret (fail-fast on `JWT_SECRET`), moved BCrypt off the event loop, closed a login-timing enumeration gap, enforced the JWT issuer, fixed `expiresIn`, declared Nimbus explicitly, added test cases. *(2 false-positive findings were rejected.)*

**Result:** 42 tests pass · Postman 20/20 assertions (Newman). Deferred: revoking disabled users before token expiry.

## Phase 2 — Customer Management (CRUD + search)

**Asked for:** customer CRUD with search/pagination; ADMIN writes, both roles read.

**Decisions**

| Choice | Picked |
|---|---|
| Authorization | ADMIN writes; USER + ADMIN read — enforced per endpoint with `@PreAuthorize` |
| Listing | search (name/email) + pagination + sort |
| Insert / concurrency | `@Version` (null ⇒ new row) → INSERT + optimistic locking |
| Who/when on row | Spring Data R2DBC auditing (`@CreatedBy`/`@LastModifiedBy` + `ReactiveAuditorAware`) |
| Update/delete history | DB-level audit trail via an H2 trigger writing `audit_log` (Envers is JPA-only, N/A on R2DBC) |

**Built**

- `customers` table + `Customer` entity + R2DBC coroutine repository
- `POST` / `GET /{id}` / `PUT /{id}` / `DELETE /{id}` under `/api/customers`
- `GET /api/customers` with `search`, `page`, `size`, `sort` (R2dbcEntityTemplate + count)
- Bean-validated request DTOs; `404` not-found and `409` duplicate-email handling
- Method-level role checks (`@EnableReactiveMethodSecurity` + `@PreAuthorize`) on every endpoint, with a full success-and-403 role-matrix test suite
- `created_by` / `last_modified_by` / timestamps via Spring Data R2DBC auditing; `update`/`delete` history written to `audit_log` by a DB trigger (caveat: a delete is attributed to the row's last modifier on H2 — exact deleter attribution is a Postgres `SET LOCAL` drop-in)
- Postman: **Customers** folder (create → get → list → update → USER-403 → delete) with tests

**Process:** same as Phase 1 — clarify → implement → unit + integration tests → verify with Newman.

**Result (project total):** 74 tests pass · 96.2% instr / 79.5% branch coverage · Postman 30/30 assertions (Newman).

## Phase 3 — Containerization & Kubernetes

**Asked for:** a Dockerfile, docker-compose, and Kubernetes manifests.

**Built**

- Multi-stage **Dockerfile** (Temurin 21; Gradle build → JRE runtime): non-root user, container-aware heap (`MaxRAMPercentage`), Actuator `HEALTHCHECK`
- **docker-compose.yml**: app (`prod` profile) + Redis, with healthchecks and `depends_on: service_healthy`
- **k8s/**: Namespace, ConfigMap, Secret, Redis (Deployment + Service), app (Deployment + Service) with liveness/readiness probes, resource requests/limits, read-only root FS + non-root + dropped caps + `/tmp` emptyDir; plus a README (build → load → apply → test)
- **Actuator** health (liveness/readiness groups) added for the probes and permitted unauthenticated

**Verified**

- `docker build` succeeds; the container boots with health **`UP`** (`liveness`+`readiness`) and `POST /api/auth/login` returns **200**
- `docker compose config` valid; k8s manifests parse; 74 tests still green

**Caveat:** data is in-memory H2 (per pod), so replicas stay at 1 — scaling out needs Postgres (add `r2dbc-postgresql`, point the `prod` datasource at it, and port the schema + H2 audit trigger to Postgres). The Redis-backed rate limiter is already cluster-safe.

## Phase 4 — CI

**Asked for:** a CI workflow.

**Built**

- GitHub Actions (`.github/workflows/ci.yml`):
  - **build** job — JDK 21 + Gradle cache, `./gradlew build` (unit + integration tests, including the Testcontainers Redis test since runners have Docker; JaCoCo), uploads reports as an artifact.
  - **image** job (after build) — builds the Docker image and pushes to GHCR (`ghcr.io/<owner>/<repo>`, `latest` + `sha`) on `main`; build-only (no push) on PRs.
- Triggers on push to `main` and on pull requests; concurrency-cancels superseded runs.

**Verified:** workflow YAML valid; underlying steps verified locally (`./gradlew build` green, Docker image builds). It runs on GitHub once a remote is added and pushed.
