# Postman / Newman

API tests for the Customer Management service — runnable interactively in Postman or headless with Newman.

## Files

| File | Purpose |
|---|---|
| `customer-management.postman_collection.json` | The request collection, organised into folders, each request carrying assertions. |
| `customer-management-local.postman_environment.json` | The **Local** environment (base URL, demo credentials, and variables the tests populate). |

## Prerequisites

- The backend running and reachable (default `http://localhost:8080`), with the seeded demo accounts present (`admin` / `admin123`, `user` / `user123` — Flyway seeds these on a fresh start).
- For headless runs: [Newman](https://github.com/postmanlabs/newman) (`npm i -g newman`, or use `npx newman` with no install).

## Run in Postman

1. **Import** both files (Import → Files), or drag them in.
2. Select **Customer Management - Local** from the environment dropdown (top right).
3. Run the whole collection with the **Collection Runner**, or run folders/requests individually.

> Run the requests **top-to-bottom**. The `Auth` folder logs in and stores the bearer tokens that every other folder reuses, and `Customers` creates a record whose id later requests read, update, and delete.

## Run with Newman

From the repository root:

```bash
npx newman run postman/customer-management.postman_collection.json \
  -e postman/customer-management-local.postman_environment.json
```

Point it at a different host/port (e.g. a throwaway instance on `:8081`) by overriding `baseUrl`:

```bash
npx newman run postman/customer-management.postman_collection.json \
  -e postman/customer-management-local.postman_environment.json \
  --env-var "baseUrl=http://localhost:8081"
```

A green run reports **0 failed** across all requests and assertions (currently 19 requests / 34 assertions).

## Environment variables

| Variable | Set by | Notes |
|---|---|---|
| `baseUrl` | you | API root; defaults to `http://localhost:8080`. |
| `adminUsername` / `adminPassword` | preset | ADMIN demo credentials (`admin` / `admin123`). |
| `userUsername` / `userPassword` | preset | USER demo credentials (`user` / `user123`). |
| `adminAccessToken` | `Auth → Login (admin)` | Bearer token used by the Admin/Customers write requests. |
| `userAccessToken` | `Auth → Login (user)` | Bearer token used by the role-negative (403) requests. |
| `accessToken` | login tests | Most-recent token (convenience). |
| `customerId` / `customerEmail` | `Customers → Create customer (admin)` | Captured from the created record, reused by the get/update/delete requests. |

The token and customer variables start empty and are filled in by test scripts as the collection runs — you don't set them by hand.

## What's covered

| Folder | Requests |
|---|---|
| **Auth** | Login (admin), Login (user), Login — wrong password (401), Login — missing fields (400), Change own password (admin), Restore password (admin) |
| **User** | Get current user `/api/me` (200), Get current user — no token (401) |
| **Admin** | Admin ping — ADMIN token (200), Admin ping — USER token (403) |
| **Customers** | Create (admin), Create — invalid email (400), Get, List & search, Update, Create as USER (403), Delete |
| **Docs** | OpenAPI spec `/v3/api-docs` (200), Swagger UI `/swagger-ui.html` (200) |

Each request asserts its status code and, where relevant, response shape (e.g. a non-empty bearer token, a page envelope, the created id). Both happy-path and negative cases (401 / 403 / 400 / 409) are included so the run exercises authentication, role enforcement, and validation.

## Notes

- **Errors** follow RFC 7807 (`application/problem+json`).
- **Rate limiting** is per-IP; repeatedly hammering the `Auth` requests against a rate-limited server can return `429`. The backend's test profile disables the limiter (`RATELIMIT_ENABLED=false`) if you want to avoid that during repeated runs.
- The `Change own password (admin)` request is paired with `Restore password (admin)` so a run leaves the admin password back at its seeded value.
