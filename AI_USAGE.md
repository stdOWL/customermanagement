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

## Phase 5 — Final review & hardening

**Asked for:** a final review/hardening pass before frontend work.

**Process:** three independent review agents (security, reactive/data, build/ops) over the whole backend; findings verified against the code, then fixed.

**Confirmed sound:** method security enforced on suspend handlers; no SQL injection (parameterized R2DBC criteria + trigger `PreparedStatement`); JWT pinned to HS256 with issuer/expiry validation and ≥32-byte fail-fast secret; login enumeration-safe; no event-loop blocking; container/k8s hardening (non-root, read-only rootfs, dropped caps) and least-privilege CI.

**Fixed:**

- `X-Forwarded-For` is trusted only when `ratelimit.trust-forwarded-for=true` (default off) — closes a per-IP rate-limit bypass.
- Container HEALTHCHECK uses `/actuator/health/liveness` (excludes Redis) so a Redis blip doesn't restart the app.
- Duplicate-email race now returns 409 (unique-violation translated) instead of 500.
- `/actuator` excluded from the rate limiter so health probes are never throttled.
- k8s Secret is a fail-fast template (placeholder `< 32` bytes) + `kubectl create secret` guidance — no usable secret committed.

**Accepted (documented trade-offs):** seeded demo creds + compose dev secret (intended; the SPA needs known logins), rate-limiter fail-open (availability), delete-actor = last modifier on H2 (Postgres `SET LOCAL` is the drop-in), k8s `latest` tag / Redis auth (prod follow-ups), CORS (next, with the frontend).

**Simplification pass:** four parallel cleanup agents (reuse/simplification/efficiency/altitude) confirmed the code is already tight; applied three safe wins — removed a dead `AuditAction` enum, used `@AuthenticationPrincipal` in `MeController` (dropping a manual security-context unwrap + cast), and folded sort-direction parsing into `Sort.Direction.fromOptionalString`. Skipped suggestions that would add complexity or undo deliberate design (query parallelization, dropping the duplicate-email pre-check, a config-driven rate-limit tier engine).

**Result (project total):** 75 tests pass.

## Self-service password change

**Asked for:** a password-change method for every user (USER and ADMIN).

**Built:** `POST /api/auth/change-password` — any authenticated user changes their **own** password (username comes from the JWT, never the request body). Verifies the current password (BCrypt, off the event loop), enforces new ≠ current and an 8-char minimum, then updates via a targeted `UPDATE` (no full-entity rewrite). Returns 204; 400 for wrong-current / reused / too-short. Postman gained a change + restore pair.

**Verified:** 84 tests pass (6 integration + 3 service unit tests); Newman 32/32 assertions.

## Database migrations (Flyway)

**Asked for:** integrate Flyway.

**Built:** Flyway owns the schema/seed and runs over **JDBC** (it has no R2DBC support) while the app runs on **R2DBC** — both pointed at the **same** in-memory H2 (shared db name + `DB_CLOSE_DELAY=-1` keeps it alive for the JVM). `schema.sql`/`data.sql` became `db/migration/V1__init.sql` (tables + the audit trigger) and `V2__seed_users.sql`; `spring.sql.init` is disabled. The H2 trigger registered via JDBC still fires on R2DBC writes.

**Verified:** 84 tests pass — the integration suite proves migrate-over-JDBC then read-over-R2DBC end to end; `PasswordChangeIntegrationTest` switched to capture/restore because the shared in-memory DB no longer resets per context. (Postgres later = add `r2dbc-postgresql` + a JDBC URL + Postgres-flavoured migrations, since the H2 trigger is H2-specific.)

## Frontend (React SPA)

**Asked for:** a React + TypeScript frontend, full scope, with a component library.

**Built:** a Vite + **React 19 + TypeScript** SPA in `frontend/` using **MUI**:

- JWT login (token in `localStorage`; axios interceptors attach the bearer and bounce to `/login` on 401) and logout.
- Customer list with **debounced search**, server-side **pagination & sorting**, and create/edit/delete dialogs — write actions are shown only to `ADMIN` (role-aware UI).
- Profile page with **self-service password change**.
- Protected routes and an app layout (nav, signed-in chip, logout).
- **Allica Bank logo** on the login page (inline SVG — a placeholder for the official asset).
- Backend: **CORS** enabled (`cors.allowed-origins`, defaulting to the Vite dev origin) so the browser app can call the API.

**Email validation hardening:** the default `@Email` (and the browser's `type="email"`) accept addresses with no real domain (e.g. `test@t`). Tightened both sides with a matching regex requiring a dotted domain + TLD — `@Email(regexp=…)` on `CustomerRequest` (backend) and an inline field error in the create/edit form (frontend), so the two agree on what "valid" means.

**Verified:** `npm run build` (TypeScript typecheck + Vite build) is clean; the CORS preflight is covered by a backend integration test against a live server; the whole SPA was driven end-to-end in a real browser (login → JWT → authorized data load → role-aware UI). **87 backend tests pass**, including a case asserting `test@t` is rejected.

## API documentation (OpenAPI examples + Swagger auto-auth)

**Asked for:** richer OpenAPI — endpoint descriptions and example responses — plus Postman docs; then make Swagger apply the login token automatically instead of copy-pasting it into the Authorize dialog.

**Built:**

- **OpenAPI annotations** across every endpoint and DTO — `@Operation` summaries/descriptions, `@Tag` groups, `@Parameter` docs for the search/paging/sort params, `@Schema` field examples (e.g. `admin`, `jane.doe@example.com`), and `@ApiResponse` **example bodies** for each status code. The error examples are the real `application/problem+json` payloads (`Invalid username or password`, `A customer with that email already exists`, `Customer … not found`, `Rate limit exceeded…`). The OpenAPI `info` gained the login→Authorize flow, demo accounts, and the error/rate-limit conventions.
- **Swagger auto-auth** — a springdoc `SwaggerIndexTransformer` injects a `responseInterceptor` into `swagger-initializer.js`, so a successful `POST /api/auth/login` auto-registers the returned `accessToken` as the `bearerAuth` credential (with `persistAuthorization`). The standard `/swagger-ui.html` is otherwise unchanged. *(Chosen by the user over a separate custom UI page or cookie-based auth.)*
- **Postman guide** — [`postman/README.md`](postman/README.md): import, run order, Newman commands (incl. `--env-var baseUrl`), the environment-variable table, and coverage. The collection also gained a negative case asserting an invalid email (`test@t`) is rejected with `400`.

**Verified:** booted the service and inspected `/v3/api-docs` (summaries, examples, schema examples all present); drove Swagger UI in a real browser — after executing login the bearer token was applied automatically, with no copy-paste. **88 backend tests pass** (incl. a guard test asserting the interceptor is injected); Newman 34/34 assertions.

## Cloud Run deployment (Terraform + bundled SPA)

**Asked for:** the cheapest way to host this, then minimal Terraform for it, then to actually deploy — backend first, then the React frontend served from the same place.

**Decisions**

| Choice | Picked |
|---|---|
| Provider | Google Cloud Run — scale-to-zero, large free tier (≈ $0 for a demo) |
| IaC | Terraform (GKE Autopilot was scoped first, then dropped for Cloud Run's simplicity/cost) |
| Database | Keep in-memory H2 (no managed DB); in-memory rate limiter (no Redis) |
| Frontend hosting | Served from the backend (one URL, no CORS) over Firebase/GCS options |

**Built**

- **`terraform/`** — minimal Cloud Run stack: Artifact Registry, a Secret Manager JWT (auto-generated), a least-privilege runtime service account, and the Cloud Run service (scale 0→1, public invoker, JWT injected from Secret Manager, CORS allow-list via `cors_allowed_origins`). Idle ≈ $0.
- **SPA served from the backend** — `SpaWebFilter` forwards browser navigation routes to `index.html` (client-side routes survive a refresh); the SPA is built same-origin (`VITE_API_BASE_URL=""`) and bundled into the jar's `static/`; security permits the static paths. One Cloud Run URL serves both UI and API.

**Deployed & verified** on a live Cloud Run URL: health UP, login → JWT, `/api/me` 200, Swagger 200, and the SPA renders and logs in end-to-end.

**Bumps fixed along the way** (each diagnosed against the live service):

- Artifact Registry rejects the project **number** → used the project **ID** for the provider (verified non-destructive: in-place, no replacements).
- An **orphaned** Cloud Run service from a half-failed apply → deleted via the REST API + ADC, then re-applied.
- **buildx** permission error → `BUILDX_CONFIG=/tmp/buildx`; built the amd64 image from a clean context with the host-built jar (avoids slow emulated Gradle and the repo `.dockerignore`).
- **/actuator/health DOWN** → disabled the phantom Redis health indicator (no Redis in this deploy).
- **Static assets 403 from the page** → Vite module scripts are fetched in CORS mode (send `Origin` even same-origin); added the service's own origin to `CORS_ALLOWED_ORIGINS`.

**Note:** the SPA is bundled by a manual `frontend/dist → static/` copy at deploy time (gitignored). A Gradle task that builds the frontend before `bootJar` would let a plain `./gradlew build` reproduce it.

## CI/CD — deploy to Cloud Run

**Asked for:** wire CI/CD up to Google Cloud.

**Built:**

- **Full-stack image** — the Dockerfile gained a node stage that builds the SPA (same-origin) and bundles it into the jar before `bootJar`, so `docker build` alone now produces a reproducible UI+API image (this also closes the manual-bundling gap above).
- **GitHub Actions `deploy` job** (on push to `main`) — keyless **Workload Identity Federation** auth → push the image to **Artifact Registry** → `gcloud run deploy`. The existing build/test and GHCR jobs stay.
- **Terraform `cicd.tf`** — the GCP side of keyless auth (gated by a `github_repository` var, so a plain demo apply stays minimal): a WIF pool + GitHub OIDC provider locked to the repo via an attribute condition, a deployer SA with `run.admin` + `artifactregistry.writer` + `serviceAccountUser` on the runtime SA, and outputs for the GitHub repo variables. `ignore_changes` on the Cloud Run image so Terraform (infra) and CI (image) don't fight over it.

**Activate:** `terraform apply -var github_repository=owner/repo`, then set repo variables `GCP_PROJECT_ID` / `GCP_REGION` / `GCP_WORKLOAD_IDENTITY_PROVIDER` / `GCP_DEPLOYER_SA` (the last two are Terraform outputs).

**Verified:** `terraform validate` and the workflow YAML parse both pass; the full-stack image builds via `docker build`.
