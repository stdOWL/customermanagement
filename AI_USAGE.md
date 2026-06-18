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

**Process:** clarify → implement → test → AI adversarial self-review → fix → re-verify.

**Review fixes:** removed committed JWT secret (fail-fast on `JWT_SECRET`), moved BCrypt off the event loop, closed a login-timing enumeration gap, enforced the JWT issuer, fixed `expiresIn`, declared Nimbus explicitly, added test cases. *(2 false-positive findings were rejected.)*

**Result:** 27 tests pass · 97.7% / 93.8% coverage · Postman 20/20 assertions (Newman). Deferred: revoking disabled users before token expiry.
