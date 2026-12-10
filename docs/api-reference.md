# API reference

Base URL (development): `http://localhost:8080`. All bodies are JSON (`Content-Type: application/json`). Machine-readable documentation is generated from the code at `/v3/api-docs` with Swagger UI at `/swagger`. The examples below were captured from a running instance.

## Conventions

**Authentication.** Log in with `POST /auth/login`; the response sets the `JSESSIONID` cookie, which must accompany every later request (`credentials: 'include'` in browsers, `-b cookiejar` in curl). Endpoints marked *session* return `401` without a valid session.

**CSRF.** Every response carries an `XSRF-TOKEN` cookie. `POST`, `PUT` and `DELETE` requests – including login and registration – must send its value in the `X-XSRF-TOKEN` header, otherwise they fail with `403`. `GET /auth/me` is a convenient first call to obtain the cookie:

```bash
B=http://localhost:8080
curl -s -c jar -b jar $B/auth/me > /dev/null          # 401, but stores XSRF-TOKEN
T=$(grep XSRF jar | awk '{print $7}')
curl -s -c jar -b jar -H "X-XSRF-TOKEN: $T" -H 'Content-Type: application/json' \
     -d '{"email":"me@example.com","password":"senha-segura-1"}' $B/auth/login
# after login, re-read the token: T=$(grep XSRF jar | awk '{print $7}')
```

**Error body.** Every failure uses the same shape; `fieldErrors` is present only for validation errors (`400`):

```json
{ "error": "Informe uma descrição.", "fieldErrors": { "title": "Informe uma descrição.", "categoryId": "Selecione uma categoria." } }
```

| Status | Meaning |
|--------|---------|
| `400` | Validation failed, malformed JSON, or a business rule was violated (for example unknown category) |
| `401` | No/expired session, or wrong credentials on login |
| `403` | CSRF token missing or wrong; or login refused because the e-mail is not verified |
| `404` | Resource does not exist **or belongs to another user** |
| `409` | Username or e-mail already in use |
| `429` | Too many failed logins; see the `Retry-After` header (seconds) |
| `500` | Unexpected error (details are only in the server log) |

**Money and dates.** Amounts are JSON numbers with at most two decimals. Timestamps are ISO-8601 local date-times without zone (`2026-12-09T18:30:00`). Transaction `type` is `income` or `expense`.

---

## Authentication

### `POST /auth/register` – public

Creates an account (does not log in).

| Field | Rules |
|-------|-------|
| `username` | required, ≤ 50 characters, unique |
| `email` | required, valid e-mail, ≤ 100 characters, unique (case-insensitive) |
| `password` | required, 8–72 characters |

```json
// request
{ "username": "maria", "email": "maria@example.com", "password": "senha-segura-1" }
// 201 Created
{ "id": 7, "username": "maria", "email": "maria@example.com", "emailVerified": true }
```

`emailVerified` is `true` when the server has no mail configuration (nothing to verify) and `false` for new accounts when it has.

Errors: `400` with `fieldErrors` (e.g. `{"error":"Informe um e-mail válido.","fieldErrors":{"email":"Informe um e-mail válido.","username":"Informe o nome de usuário.","password":"A senha deve ter entre 8 e 72 caracteres."}}`), `409` (`E-mail já cadastrado.` / `Nome de usuário já cadastrado.`).

### `POST /auth/login` – public

```json
// request
{ "email": "maria@example.com", "password": "senha-segura-1" }
// 200 OK  + Set-Cookie: JSESSIONID=...; Path=/; HttpOnly; SameSite=Lax
{ "id": 7, "username": "maria", "email": "maria@example.com" }
```

Errors: `400` (blank fields), `401 {"error":"E-mail ou senha incorretos."}` – identical for unknown e-mail and wrong password; `429 {"error":"Muitas tentativas. Tente novamente em alguns minutos."}` with `Retry-After` after 5 failures for the same e-mail and address (20 per address); `403` if `REQUIRE_EMAIL_VERIFICATION=true`, mail is configured and the e-mail is unconfirmed.

### `POST /auth/forgot-password` – public

`{ "email": "maria@example.com" }` → always `202 Accepted`, whether or not the address exists. If it does and mail is configured, a link (`<FRONTEND_URL>/reset-password?token=…`, valid 1 hour) is e-mailed. Without `MAIL_HOST` nothing is sent.

### `POST /auth/reset-password` – public

`{ "token": "…", "newPassword": "8–72 characters" }` → `204`. Ends **all** sessions of that user. `400` for an unknown, expired or already used token (`{"error":"Link inválido ou expirado."}`) or an invalid password.

### `POST /auth/verify-email` – public

`{ "token": "…" }` → `204` and the account becomes verified (24-hour, single-use link). `400` as above.

### `POST /auth/logout` – session

Invalidates the session and deletes the cookie. `200`, empty body.

### `GET /auth/me` – session

Returns the logged-in user (same shape as login). `401` when there is no session.

## Profile

### `POST /api/user/edit` – session

Partial update; omitted or `null` fields are unchanged.

```json
// request
{ "username": "maria2", "email": "maria2@example.com" }
// 200 OK
{ "id": 7, "username": "maria2", "email": "maria2@example.com", "emailVerified": false }
```

Changing the e-mail resets `emailVerified` to `false` (and sends a link) when mail is configured.

Errors: `400` (invalid e-mail, blank value, length), `409` (value belongs to another account).

### `POST /api/user/password` – session

`{ "currentPassword": "…", "newPassword": "8–72 characters" }` → `204`. Ends the user's **other** sessions; the caller stays logged in. `400 {"error":"Senha atual incorreta."}` for a wrong current password (deliberately not `401`, which clients treat as "session expired").

### `POST /api/user/resend-verification` – session

`202`. Re-sends the verification link if the e-mail is unverified and mail is configured; otherwise does nothing.

## Categories

### `GET /api/categories` – session

```json
[ { "id": 1, "name": "Salário", "type": "income" }, { "id": 8, "name": "Alimentação", "type": "expense" } ]
```

17 categories are seeded (ids 1–7 income, 8–17 expense); clients should read this list instead of hard-coding ids.

## Transactions

All transaction endpoints act on the caller's own data. The owner is taken from the session; a `userId` in a request body is ignored.

Transaction object:

```json
{ "id": 31, "title": "Supermercado", "amount": 152.30, "dateTime": "2026-12-09T18:30:00",
  "categoryId": 8, "categoryName": "Alimentação", "type": "expense" }
```

### `GET /api/transactions` – session

Array of the caller's transactions, newest first (`dateTime` descending, then `id` descending).

### `POST /api/transactions` – session

| Field | Rules |
|-------|-------|
| `categoryId` | required, must exist |
| `title` | required, not blank, ≤ 100 characters |
| `amount` | required, ≥ 0.01, at most 13 integer and 2 fractional digits |
| `dateTime` | optional; defaults to the current server time |

```json
// request
{ "categoryId": 8, "title": "Supermercado", "amount": 152.30, "dateTime": "2026-12-09T18:30:00" }
// 201 Created – the transaction object above
```

Errors: `400` – e.g. `{"error":"Informe uma descrição.","fieldErrors":{"title":"Informe uma descrição.","categoryId":"Selecione uma categoria.","amount":"O valor deve ser maior que zero."}}`, or `{"error":"Categoria não encontrada."}`.

### `PUT /api/transactions/{id}` – session

Replaces `categoryId`, `title`, `amount` and (when supplied) `dateTime`; same rules as `POST`. `200` with the updated transaction, `404 {"error":"Transação não encontrada."}` if it does not exist or is not yours.

### `DELETE /api/transactions/{id}` – session

`204 No Content`, or `404` as above.

### `GET /api/transactions/summary` – session

Dashboard figures computed on the server with exact decimal arithmetic. See [architecture.md#business-rules](architecture.md#business-rules) for the precise definitions.

```json
{
  "balance": -152.30, "totalIncome": 0, "totalExpense": 152.30,
  "weekIncome": 0, "weekExpense": 152.30,
  "monthly": [ { "month": "2026-07", "income": 0, "expense": 0 }, "... 6 entries, oldest first ...",
               { "month": "2026-12", "income": 0, "expense": 152.30 } ],
  "expensesThisMonth": [ { "categoryId": 8, "categoryName": "Alimentação", "total": 152.30 } ]
}
```
