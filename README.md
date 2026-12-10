# FinanceApp

A personal finance manager: register your income and expenses, see your balance at a glance and understand where your money goes. The application is a Spring Boot REST API with a React single-page client. The user interface is in Brazilian Portuguese and amounts are shown in BRL.

> Status: a learning project that is functional end to end. It has no license file; all rights are reserved by the author until one is added.

## Features

- **Accounts** – registration (unique username and e-mail, password of 8–72 characters), login, logout and profile editing (username / e-mail).
- **Sessions** – server-side session in an `HttpOnly`, `SameSite=Lax` cookie, CSRF protection, passwords stored as BCrypt hashes. See [Authentication & security](#authentication--security).
- **Transactions** – create, list, edit and delete income and expense entries. Every entry belongs to a category (17 are seeded) which decides whether it is income or an expense. Users can only ever see and change their own data.
- **Dashboard** – current balance, income and expenses of the last 7 days, income vs. expenses for the last 6 months, this month's expenses by category and the latest transactions.
- **Transaction history** – search, filter by type / category / date range, edit, delete with confirmation, and totals for the filtered set.
- **API docs** – OpenAPI JSON at `/v3/api-docs` and Swagger UI at `/swagger` (the exact endpoint reference is in [docs/api-reference.md](docs/api-reference.md)).

## Technology stack

| Layer | Technology |
|-------|------------|
| Backend | Java 24 (verified on 25), Spring Boot 3.5.3, Spring Web, Spring Data JPA / Hibernate, Spring Security, Bean Validation, springdoc-openapi 2.8.9 |
| Database | PostgreSQL (tested with 16); H2 in-memory for automated tests |
| Frontend | React 19, React Router 7, Axios, Create React App 5 (`react-scripts`), plain CSS with design tokens (no UI framework) |
| Build | Maven (wrapper included), npm |

## Architecture overview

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

## Project structure

```text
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
│       └── test/                 Unit + integration tests (H2)
├── frontend/                     React single-page app
│   └── src/{components,context,pages,services,styles,utils}
├── docs/                         Architecture, database, API, development, frontend
├── docker-compose.yml            Development PostgreSQL
├── .env.example                  Backend / database environment template
├── CONTRIBUTING.md
└── CHANGELOG.md
```

## Prerequisites

- **JDK 24 or newer** (the build targets Java 24; verified with 25).
- **Node.js and npm** (verified with Node 24).
- **PostgreSQL** (verified with 16) – or Docker, to run the provided `docker-compose.yml`.

Maven does not need to be installed; use the wrapper (`backend/mvnw`).

## Installation & setup

```bash
git clone <repository-url> FinanceApp
cd FinanceApp
cp .env.example .env                              # then edit DB_PASSWORD
cp frontend/.env.example frontend/.env.local      # optional: only to change the API URL
(cd frontend && npm ci)
```

### Environment configuration

The backend reads these environment variables (names match `backend/src/main/resources/application.properties`):

| Variable | Required | Default | Purpose |
|----------|----------|---------|---------|
| `DB_USERNAME` | yes | – | Database user |
| `DB_PASSWORD` | yes | – | Database password |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/financeapp` | JDBC URL |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:3000` | Comma-separated browser origins allowed to call the API |
| `SESSION_TIMEOUT` | no | `7d` | Idle session timeout |
| `SESSION_COOKIE_SECURE` | no | `false` | Set to `true` behind HTTPS |
| `JPA_SHOW_SQL` | no | `false` | Log SQL statements |

The frontend reads `REACT_APP_API_URL` (default `http://localhost:8080`). **Never commit `.env`**; it is git-ignored.

### Database setup

Start PostgreSQL with the provided compose file (it uses `DB_USERNAME` / `DB_PASSWORD` from `.env` and creates the `financeapp` database):

```bash
docker compose up -d db
```

Or use an existing server: create a database named `financeapp` and a user matching your `.env`.

There is no migration tool yet. On start-up Hibernate runs with `ddl-auto=update`, which creates the tables (`users`, `categories`, `transactions`) and sequences, and `CategorySeeder` inserts the 17 default categories when the `categories` table is empty. Details: [docs/database.md](docs/database.md).

## Running the application

```bash
# Terminal 1 – API on http://localhost:8080
set -a; source .env; set +a
cd backend && ./mvnw spring-boot:run

# Terminal 2 – web app on http://localhost:3000
cd frontend && npm start
```

Open <http://localhost:3000>, create an account and add your first transaction. Swagger UI is at <http://localhost:8080/swagger>.

Production build of the client: `cd frontend && npm run build` (output in `frontend/build/`). No deployment workflow exists in this repository.

## Authentication & security

- **Login** verifies the BCrypt hash and creates a server-side session; the browser only holds the opaque `JSESSIONID` cookie (`HttpOnly`, `SameSite=Lax`, `Secure` when `SESSION_COOKIE_SECURE=true`). The session id is rotated on login and invalidated on logout.
- **Authorization** – everything except `POST /auth/register`, `POST /auth/login` and the API docs requires a session. The owner of a transaction always comes from the session, never from the request, and other users' transactions are answered with `404`.
- **CSRF** – double-submit cookie: the API sets a readable `XSRF-TOKEN` cookie and requires its value in the `X-XSRF-TOKEN` header on `POST`/`PUT`/`DELETE`. The client sends it automatically.
- **Errors** return `{"error": "...", "fieldErrors": {...}}` and never stack traces. Login failures are deliberately indistinguishable (wrong password vs. unknown e-mail).
- **Not implemented**: rate limiting / lockout, password change and reset, e-mail verification. Sessions live in server memory (lost on restart).

Full details: [docs/architecture.md#authentication-and-session-lifecycle](docs/architecture.md#authentication-and-session-lifecycle).

## Testing

```bash
cd backend && ./mvnw test                          # 22 tests, no external database needed (H2)
cd frontend && CI=true npm test -- --watchAll=false # 19 unit tests
cd frontend && CI=true npm run build                # compiles; warnings fail the build
cd backend && ./mvnw javadoc:javadoc                # API docs in target/reports/apidocs
```

See [docs/development.md](docs/development.md) for what the tests cover.

## API documentation

Endpoint summary (all JSON; details, payloads and error cases in [docs/api-reference.md](docs/api-reference.md)):

| Method & path | Auth | Purpose |
|---------------|------|---------|
| `POST /auth/register` | – | Create an account |
| `POST /auth/login` | – | Start a session |
| `POST /auth/logout` | session | End the session |
| `GET /auth/me` | session | Current user |
| `POST /api/user/edit` | session | Update username / e-mail |
| `GET /api/categories` | session | List categories |
| `GET /api/transactions` | session | List own transactions |
| `GET /api/transactions/summary` | session | Dashboard figures |
| `POST /api/transactions` | session | Create a transaction |
| `PUT /api/transactions/{id}` | session | Replace a transaction |
| `DELETE /api/transactions/{id}` | session | Delete a transaction |

## UI overview

| Route | Screen |
|-------|--------|
| `/login`, `/register` | Authentication (split layout with a brand panel on wide screens) |
| `/dashboard` | Balance, last-7-days income/expenses, monthly chart, expenses by category, recent transactions |
| `/history` | Searchable, filterable transaction list with edit and delete |
| `/profile` | Edit username and e-mail |

The layout uses a persistent sidebar on laptops and a drawer menu on tablets and phones; the transaction table turns into a card list on narrow screens. See [docs/frontend.md](docs/frontend.md).

## Troubleshooting

| Symptom | Cause / fix |
|---------|-------------|
| Backend fails with `Connection refused` | PostgreSQL is not running or `DB_URL` is wrong. `docker compose up -d db`, then retry. |
| `FATAL: password authentication failed for user "${DB_USERNAME}"` (literal `${DB_USERNAME}`) | The variables are not exported in the shell that starts Maven: `set -a; source .env; set +a`. With real values, the same message means the credentials do not match the database. |
| Login works but every call returns `401` / `403` in the browser | The SPA is served from an origin that is not in `CORS_ALLOWED_ORIGINS`, or cookies are blocked. |
| `403 Requisição não autorizada` on writes with curl | Missing CSRF header: send the `XSRF-TOKEN` cookie value as `X-XSRF-TOKEN` (see the API reference). |
| `./mvnw: Permission denied` | `chmod +x backend/mvnw` (fixed in this repository, but may reappear on file systems that drop the executable bit). |
| Port 5432 / 8080 / 3000 already in use | Stop the other process or change the port mapping. |
| Everyone is logged out after restarting the backend | Expected: sessions are kept in memory. |

## Future improvements

Not implemented; listed so they are not mistaken for features:

- Database migrations (Flyway/Liquibase) instead of `ddl-auto=update`.
- Login rate limiting, password change/reset and e-mail verification.
- Persistent / shared sessions (for example Spring Session) before running more than one instance.
- Server-side pagination and filtering of transactions.
- Per-user categories and budgets.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Notable changes are listed in [CHANGELOG.md](CHANGELOG.md).
