# FinanceApp

[Português](README.md) · **English**

A personal finance manager: register your income and expenses, see your balance at a glance and understand where your money goes. The application is a Spring Boot REST API with a React single-page client. The user interface is in Brazilian Portuguese and amounts are shown in BRL.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![tests Playwright](https://img.shields.io/badge/tests-Playwright-2EAD33?logo=playwright&logoColor=white)

> **Status:** a learning project that is functional end to end.

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Architecture](#architecture)
- [Authentication and security](#authentication-and-security)
- [API](#api)
- [Screens](#screens)
- [Tests](#tests)
- [Troubleshooting](#troubleshooting)
- [Future improvements](#future-improvements)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Accounts** – registration (unique username and e-mail, password of 8–72 characters), login, logout, profile editing, password change, and – when an SMTP server is configured – password reset and e-mail verification by single-use links.
- **Sessions** – database-backed session in an `HttpOnly`, `SameSite=Lax` cookie (survives restarts), CSRF protection, login throttling, passwords stored as BCrypt hashes. See [Authentication and security](#authentication-and-security).
- **Transactions** – create, list, edit and delete income and expense entries. Every entry belongs to a category (17 are seeded) which decides whether it is income or an expense. Users can only ever see and change their own data.
- **Dashboard** – current balance, income and expenses of the last 7 days, income vs. expenses for the last 6 months, this month's expenses by category and the latest transactions.
- **Transaction history** – search, filter by type / category / date range, edit, delete with confirmation, and totals for the filtered set.
- **API docs** – OpenAPI JSON at `/v3/api-docs` and Swagger UI at `/swagger` (the exact endpoint reference is in [docs/api-reference.md](docs/api-reference.md)).

## Tech stack

| Layer | Choice |
|---|---|
| Backend | Java 21+ (builds with `--release 21`, verified on JDK 25), Spring Boot 3.5.3, Spring Web, Spring Data JPA / Hibernate, Spring Security, Spring Session JDBC, Spring Mail, Bean Validation, springdoc-openapi 2.8.9 |
| Database | PostgreSQL (tested with 16) with Flyway migrations; H2 in-memory for automated tests |
| Frontend | React 19, React Router 7, Axios, Create React App 5 (`react-scripts`), plain CSS with design tokens (no UI framework) |
| Build & test | Maven (wrapper included), npm, JUnit 5 / MockMvc, Jest + Testing Library, Playwright + axe-core (e2e) |

## Getting started

### Prerequisites

- **JDK 21 or newer** (the build targets Java 21; verified with 25).
- **Node.js and npm** (verified with Node 24).
- **PostgreSQL** (verified with 16) – or Docker, to run the provided `docker-compose.yml`.

Maven does not need to be installed; use the wrapper (`backend/mvnw`).

### Installation

```bash
git clone https://github.com/maria-brito15/FinanceApp.git
cd FinanceApp
cp .env.example .env                              # then edit DB_PASSWORD
cp frontend/.env.example frontend/.env.local      # optional: only to change the API URL
(cd frontend && npm ci)
```

### Database setup

Start PostgreSQL with the provided compose file (it uses `DB_USERNAME` / `DB_PASSWORD` from `.env` and creates the `financeapp` database):

```bash
docker compose up -d db
```

Or use an existing server: create a database named `financeapp` and a user matching your `.env`.

The schema is managed by Flyway (`backend/src/main/resources/db/migration`) and runs automatically at start-up; Hibernate only validates it. A new database gets every migration; a database created by an earlier version of the application is recognised and baselined at version 1, then upgraded. `CategorySeeder` inserts the 17 default categories when the `categories` table is empty. Details: [docs/database.md](docs/database.md).

### Running

```bash
# Terminal 1 – API on http://localhost:8080
set -a; source .env; set +a
cd backend && ./mvnw spring-boot:run

# Terminal 2 – web app on http://localhost:3000
cd frontend && npm start
```

Open <http://localhost:3000>, create an account and add your first transaction. Swagger UI is at <http://localhost:8080/swagger>.

Production build of the client: `cd frontend && npm run build` (output in `frontend/build/`). No deployment workflow exists in this repository.

### Environment variables

The backend reads these environment variables (names match `backend/src/main/resources/application.properties`):

| Variable | Required | Default | Purpose |
|----------|----------|---------|---------|
| `DB_USERNAME` | yes | – | Database user |
| `DB_PASSWORD` | yes | – | Database password |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/financeapp` | JDBC URL |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:3000` | Comma-separated browser origins allowed to call the API |
| `SESSION_TIMEOUT` | no | `7d` | Idle session timeout |
| `MAX_FAILED_LOGINS` | no | `5` | Failed logins per e-mail + address before a lock |
| `MAX_FAILED_LOGINS_PER_ADDRESS` | no | `20` | Failed logins per address (any e-mail) before a lock |
| `LOGIN_LOCK_MINUTES` | no | `15` | Lock duration, also the counting window |
| `FRONTEND_URL` | no | `http://localhost:3000` | Base URL used in e-mail links |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | no | – / `587` / – / – / `no-reply@financeapp.local` | SMTP server. **Without `MAIL_HOST` no e-mail is sent**: accounts start verified and password reset is unavailable |
| `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | no | `true` | SMTP options |
| `REQUIRE_EMAIL_VERIFICATION` | no | `false` | Refuse login until the e-mail is confirmed (only with mail configured) |
| `SESSION_COOKIE_SECURE` | no | `false` | Set to `true` behind HTTPS |
| `JPA_SHOW_SQL` | no | `false` | Log SQL statements |

The frontend reads `REACT_APP_API_URL` (default `http://localhost:8080`). **Never commit `.env`**; it is git-ignored.

## Project structure

```
FinanceApp/
├── backend/                      Spring Boot application (Maven)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/financeapp/financeapp/
│       │   ├── config/           Security (session, CSRF, CORS), password encoder, clock
│       │   ├── controller/       REST endpoints (/auth, /api/...)
│       │   ├── dto/              Request/response records with validation
│       │   ├── exception/        Domain exceptions and the global error handler
│       │   ├── models/           JPA entities and the TransactionType enum
│       │   ├── repository/       Spring Data repositories (owner-scoped queries)
│       │   ├── security/         Session establishment, principal, CSRF cookie filter
│       │   ├── seeders/          First-start category seeding
│       │   └── service/          Business logic
│       ├── main/resources/application.properties
│       ├── main/resources/db/migration/   Flyway migrations (V1 baseline, V2 sessions, V3 tokens)
│       └── test/                 Unit + integration tests (H2)
├── frontend/                     React single-page app
│   └── src/{components,context,pages,services,styles,utils}
├── e2e/                          Playwright end-to-end + axe accessibility suite
├── docs/                         Architecture, database, API, development, frontend
├── docker-compose.yml            Development PostgreSQL
├── .env.example                  Backend / database environment template
├── CONTRIBUTING.md
└── CHANGELOG.md
```

## Architecture

```mermaid
flowchart LR
    SPA["React SPA<br/>(localhost:3000)"] -- "JSON over HTTP<br/>JSESSIONID + X-XSRF-TOKEN" --> SEC
    subgraph API["Spring Boot API (localhost:8080)"]
        SEC["Security filter chain<br/>CORS · CSRF · session"] --> C["Controllers"]
        C --> S["Services"]
        S --> R["Repositories (Spring Data JPA)"]
    end
    R --> DB[("PostgreSQL")]
```

Controllers only translate HTTP, services own the business rules (balances, ownership checks, account rules) and repositories own persistence. More detail, sequence diagrams and design decisions: [docs/architecture.md](docs/architecture.md).

## Authentication and security

- **Login** verifies the BCrypt hash and creates a session stored in the database (Spring Session JDBC); the browser only holds the opaque `JSESSIONID` cookie (`HttpOnly`, `SameSite=Lax`, `Secure` when `SESSION_COOKIE_SECURE=true`). The session id is rotated on login and invalidated on logout; sessions survive backend restarts.
- **Throttling** – after 5 failed logins for the same e-mail from the same address (or 20 from one address) login answers `429` with `Retry-After` for 15 minutes. Counters are in memory, per instance.
- **Credentials** – changing or resetting a password ends the user's other sessions. Reset and verification links are random 256-bit single-use tokens that expire (1 h / 24 h) and are stored only as SHA-256 hashes.
- **Authorization** – everything except registration, login, the recovery endpoints and the API docs requires a session. The owner of a transaction always comes from the session, never from the request, and other users' transactions are answered with `404`.
- **CSRF** – double-submit cookie: the API sets a readable `XSRF-TOKEN` cookie and requires its value in the `X-XSRF-TOKEN` header on `POST`/`PUT`/`DELETE`. The client sends it automatically.
- **Errors** return `{"error": "...", "fieldErrors": {...}}` and never stack traces. Login failures are deliberately indistinguishable (wrong password vs. unknown e-mail).
- **Limits**: throttling is per instance and keyed on the remote address (behind a reverse proxy configure `server.forward-headers-strategy`); e-mail delivery has only been tested against a mocked sender, not a live SMTP server.

Full details: [docs/architecture.md#authentication-and-session-lifecycle](docs/architecture.md#authentication-and-session-lifecycle).

## API

Endpoint summary (all JSON; details, payloads and error cases in [docs/api-reference.md](docs/api-reference.md)):

| Method & path | Auth | Purpose |
|---------------|------|---------|
| `POST /auth/register` | – | Create an account |
| `POST /auth/login` | – | Start a session |
| `POST /auth/logout` | session | End the session |
| `POST /auth/forgot-password` | – | Send a reset link (always `202`) |
| `POST /auth/reset-password` | – | Set a new password from a reset link |
| `POST /auth/verify-email` | – | Confirm an e-mail from a link |
| `GET /auth/me` | session | Current user |
| `POST /api/user/edit` | session | Update username / e-mail |
| `POST /api/user/password` | session | Change password |
| `POST /api/user/resend-verification` | session | Re-send the verification e-mail |
| `GET /api/categories` | session | List categories |
| `GET /api/transactions` | session | List own transactions |
| `GET /api/transactions/summary` | session | Dashboard figures |
| `POST /api/transactions` | session | Create a transaction |
| `PUT /api/transactions/{id}` | session | Replace a transaction |
| `DELETE /api/transactions/{id}` | session | Delete a transaction |

## Screens

| Route | Screen |
|-------|--------|
| `/login`, `/register`, `/forgot-password` | Authentication (split layout with a brand panel on wide screens) |
| `/reset-password`, `/verify-email` | Opened from e-mail links |
| `/dashboard` | Balance, last-7-days income/expenses, monthly chart, expenses by category, recent transactions |
| `/history` | Searchable, filterable transaction list with edit and delete |
| `/profile` | Edit username and e-mail, change password |

The layout uses a persistent sidebar on laptops and a drawer menu on tablets and phones; the transaction table turns into a card list on narrow screens. See [docs/frontend.md](docs/frontend.md).

## Tests

```bash
cd backend && ./mvnw test                           # 37 tests, no external database needed (H2 + Flyway)
cd frontend && CI=true npm test -- --watchAll=false  # 33 unit and component tests
cd frontend && CI=true npm run build                 # compiles; warnings fail the build
cd backend && ./mvnw javadoc:javadoc                 # API docs in target/reports/apidocs
cd e2e && npm install && node run.mjs                # 31 browser checks incl. axe-core audit (needs the stack running)
```

See [docs/development.md](docs/development.md) for what the tests cover.

## Troubleshooting

| Symptom | Cause / fix |
|---------|-------------|
| Backend fails with `Connection refused` | PostgreSQL is not running or `DB_URL` is wrong. `docker compose up -d db`, then retry. |
| `FATAL: password authentication failed for user "${DB_USERNAME}"` (literal `${DB_USERNAME}`) | The variables are not exported in the shell that starts Maven: `set -a; source .env; set +a`. With real values, the same message means the credentials do not match the database. |
| Login works but every call returns `401` / `403` in the browser | The SPA is served from an origin that is not in `CORS_ALLOWED_ORIGINS`, or cookies are blocked. |
| `403 Requisição não autorizada` on writes with curl | Missing CSRF header: send the `XSRF-TOKEN` cookie value as `X-XSRF-TOKEN` (see the API reference). |
| `./mvnw: Permission denied` | `chmod +x backend/mvnw` (fixed in this repository, but may reappear on file systems that drop the executable bit). |
| Port 5432 / 8080 / 3000 already in use | Stop the other process or change the port mapping. |
| `429` on login | Too many failed attempts; wait for `Retry-After` (15 min by default). |
| `Schema-validation: missing table/column ...` at start-up | The database schema differs from what the entities expect (for example edited by hand or migrations not applied). Compare with [docs/database.md](docs/database.md). |
| Flyway `Migrations have failed validation` (checksum mismatch) | An already applied migration file was edited. Never edit applied migrations; add a new `V<n>__...sql` instead. |
| Reset / verification e-mails never arrive | `MAIL_HOST` is not set (nothing is sent) or the SMTP settings are wrong; failures are logged as warnings without the link. |

## Future improvements

Not implemented; listed so they are not mistaken for features:

- A live SMTP integration test (e-mail is currently tested with a mocked sender) and HTML e-mail templates.
- Throttling shared across instances (for example a database- or Redis-backed counter).
- Server-side pagination and filtering of transactions.
- Per-user categories and budgets.
- Manual screen-reader testing (automated axe-core checks run in `e2e/`).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Notable changes are listed in [CHANGELOG.md](CHANGELOG.md).

## License

No license has been chosen yet. All rights are reserved.

---

Developed by [Duda P. Brito](https://dudabrito.netlify.app/)

If this project helped you, [buy me a coffee on Ko-fi](https://ko-fi.com/dudapbrt) ☕
