# Architecture

FinanceApp is a two-tier web application: a React single-page client talks JSON over HTTP to a Spring Boot API, which persists to PostgreSQL. This document describes the backend as implemented; the client is covered in [frontend.md](frontend.md), the schema in [database.md](database.md) and the endpoints in [api-reference.md](api-reference.md).

## Components and layers

```mermaid
flowchart TB
    subgraph Browser
        SPA["React SPA<br/>AuthContext · pages · services/api.js (Axios)"]
    end
    subgraph "Spring Boot (com.financeapp.financeapp)"
        direction TB
        F["Security filter chain<br/>config.SecurityConfig · security.CsrfCookieFilter"]
        subgraph Web["controller"]
            AC[AuthController]
            UC[UserController]
            TC[TransactionController]
            CC[CategoryController]
        end
        EH["exception.GlobalExceptionHandler"]
        subgraph Biz["service"]
            US[UserService]
            TS[TransactionService]
            FS[FinancialSummaryService]
        end
        SA["security.SessionAuthenticator"]
        subgraph Data["repository"]
            UR[UserRepository]
            TR[TransactionRepository]
            CR[CategoryRepository]
        end
        M["models: User · Transaction · Category · TransactionType"]
    end
    DB[("PostgreSQL")]

    SPA --> F --> Web
    Web --> Biz
    AC --> SA
    Biz --> Data --> DB
    Data --- M
    Web -. exceptions .-> EH
```

| Layer | Package | Responsibility |
|-------|---------|----------------|
| Security | `config`, `security` | Authentication boundary: session, CSRF, CORS, JSON 401/403, password encoder |
| Web | `controller`, `dto` | HTTP mapping, request validation (`@Valid`), status codes. No business rules and no try/catch. |
| Business | `service` | Account rules, ownership scoping, balance and summary calculations, transaction boundaries (`@Transactional`) |
| Persistence | `repository`, `models` | Spring Data repositories and JPA entities. Queries are owner-scoped. |
| Cross-cutting | `exception` | Domain exceptions mapped to one error body by `GlobalExceptionHandler` |

Dependencies point downwards only; services never see HTTP types, controllers never see entities beyond mapping them to DTO records. All collaborators are injected through constructors.

## Request flow: creating a transaction

```mermaid
sequenceDiagram
    participant B as Browser (SPA)
    participant S as Security filters
    participant C as TransactionController
    participant TS as TransactionService
    participant DB as PostgreSQL
    B->>S: POST /api/transactions<br/>Cookie: JSESSIONID · X-XSRF-TOKEN
    S->>S: CORS check · CSRF check · load session
    alt no/expired session
        S-->>B: 401 {"error": ...}
    else CSRF header missing/wrong
        S-->>B: 403 {"error": ...}
    end
    S->>C: authenticated request (principal = AuthenticatedUser(id))
    C->>C: @Valid TransactionRequest
    C->>TS: create(principal.id, request)
    TS->>DB: select category by id
    TS->>DB: insert transaction (user reference from session id)
    TS-->>C: TransactionResponse (type derived from category)
    C-->>B: 201 Created
```

Validation failures produce `400` with `fieldErrors`; an unknown category produces `400 {"error": "Categoria não encontrada."}`.

## Authentication and session lifecycle

The authentication model is a server-side session identified by a cookie. It replaces an earlier design in which the browser stored a plain `userId` cookie that the server trusted blindly (anyone could impersonate any user by editing the cookie).

```mermaid
sequenceDiagram
    participant B as Browser
    participant A as API
    B->>A: GET /auth/me
    A-->>B: 401 + Set-Cookie: XSRF-TOKEN (readable by JS)
    B->>A: POST /auth/login {email, password}<br/>X-XSRF-TOKEN
    A->>A: UserService.authenticate (BCrypt, case-insensitive e-mail)
    A->>A: SessionAuthenticator.establish (rotate session id, store AuthenticatedUser)
    A-->>B: 200 {id, username, email} + Set-Cookie: JSESSIONID (HttpOnly, SameSite=Lax)
    B->>A: subsequent calls with JSESSIONID (+ X-XSRF-TOKEN on writes)
    B->>A: POST /auth/logout
    A->>A: invalidate session, delete JSESSIONID
    A-->>B: 200
```

| Aspect | Implementation |
|--------|----------------|
| Password storage | BCrypt (`BCryptPasswordEncoder`, default strength). Raw passwords are never stored or logged; passwords are limited to 72 characters (BCrypt's input limit). |
| Credential check | `UserService.authenticate` returns one generic failure for unknown e-mail and wrong password, and compares against a decoy hash for unknown e-mails to keep response times comparable. |
| Session | Created by `SessionAuthenticator` via `HttpSessionSecurityContextRepository`; the principal is `AuthenticatedUser(id)`. If a session already exists its id is rotated first (session-fixation defence). |
| Cookie | `JSESSIONID`: `HttpOnly`, `SameSite=Lax`, `Secure` when `SESSION_COOKIE_SECURE=true`. Idle timeout `SESSION_TIMEOUT` (default 7 days). |
| Logout | `POST /auth/logout` (Spring Security): invalidates the session, clears the authentication and deletes the cookie. |
| CSRF | Double-submit cookie. `CookieCsrfTokenRepository` writes `XSRF-TOKEN` (not `HttpOnly`, so the SPA can read it); `CsrfCookieFilter` makes sure it is issued on every response; writes must echo it in `X-XSRF-TOKEN`. |
| CORS | Only origins from `app.cors.allowed-origins`, credentials allowed, headers `Content-Type`, `X-XSRF-TOKEN`, `Accept`. |
| Public endpoints | `POST /auth/register`, `POST /auth/login`, `/swagger`, `/swagger-ui/**`, `/v3/api-docs/**`, `/error`. Everything else requires a session. |
| Authorization | The owner id always comes from the session principal. A transaction owned by someone else is reported as `404`, so ids cannot be probed. |
| Error disclosure | Unexpected exceptions are logged server-side and answered with a generic `500`; `server.error.include-*` is `never`. |

Known limitations: no brute-force protection, sessions are in server memory (lost on restart, not shared between instances), and the double-submit cookie requires the SPA and API to share a site (cookies are host-scoped, not port-scoped, so `localhost:3000` → `localhost:8080` works).

## Business rules

Implemented in `TransactionService`, `FinancialSummaryService` and `UserService`:

1. **Direction comes from the category.** A transaction's amount is always positive; `Category.type` (`entrada`/`saida` in the database, `income`/`expense` in the API) decides whether it adds to or subtracts from the balance.
2. **Amount**: greater than zero, at most 13 integer and 2 fractional digits (`NUMERIC(15,2)`), stored and summed as `BigDecimal`. No floating-point arithmetic is used server-side.
3. **Balance** = sum of all income − sum of all expenses (all time).
4. **Last-7-days totals** include everything dated at or after `now − 7 days`, with no upper bound (future-dated entries count). This preserves the behaviour of the original client-side calculation.
5. **Monthly series**: the last 6 calendar months including the current one, oldest first, including empty months. **Expenses by category** cover the current calendar month, largest first.
6. **Dates** are `LocalDateTime` without a time zone. The client sends the picked day with a stable time of day and displays the calendar day literally; "now" on the server uses the server's default zone.
7. **Ownership**: list, update, delete and summary are scoped to the session user. Any client-supplied `userId` is ignored.
8. **Accounts**: username unique; e-mail unique case-insensitively and stored trimmed and lower-cased; profile edits are partial (`null` = unchanged) and reject blank values and duplicates.

## Design decisions

| Decision | Rationale / trade-off |
|----------|----------------------|
| Server-side session instead of JWT | Keeps the existing cookie-based model, allows real logout/invalidation and keeps credentials out of JavaScript. Trade-off: state in server memory (see limitations). |
| CSRF enabled with a cookie token | Cookie auth is exposed to CSRF; `SameSite=Lax` alone is not relied upon. Cost: the client must send the header. |
| Summary computed in the backend | One place for money arithmetic with `BigDecimal` and one query instead of the client summing floats. Trade-off: it reads all of a user's transactions (fine at personal scale; an SQL aggregate is the next step if volumes grow). |
| `TransactionType` enum over magic strings/ids | Removes the hard-coded "ids 1–7 are income" assumption from the client; categories are served by `GET /api/categories`. The legacy database literals (`entrada`/`saida`) are kept for compatibility. |
| DTOs as Java records | Immutable, concise, validated at the boundary. Entities are never serialised. |
| Lazy associations + entity graph | `Transaction.user`/`category` are lazy; the list query fetches categories in the same SQL statement (no N+1). |
| `ddl-auto=update`, no migration tool | Unchanged from the original; adding Flyway to an existing, unversioned schema needs a baseline decision and is listed as a recommendation. |
| One generic error body | `{"error", "fieldErrors"}` for every failure, produced by `GlobalExceptionHandler`; controllers have no try/catch. |
