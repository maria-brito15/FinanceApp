# Development guide

Setup, run and configuration instructions live in the [README](../README.md); this guide covers how to work on the code.

## Everyday commands

| Task | Command |
|------|---------|
| Start the database | `docker compose up -d db` |
| Run the API | `set -a; source .env; set +a; cd backend && ./mvnw spring-boot:run` |
| Run the web app | `cd frontend && npm start` |
| Backend tests | `cd backend && ./mvnw test` |
| Frontend tests | `cd frontend && CI=true npm test -- --watchAll=false` |
| Frontend build check | `cd frontend && CI=true npm run build` (treats warnings as errors) |
| End-to-end + accessibility | start the stack, then `cd e2e && npm install && node run.mjs` (env: `APP_URL`, `CHROME_PATH`, optional `SHOTS_DIR`) |
| Generate JavaDoc | `cd backend && ./mvnw javadoc:javadoc` → `backend/target/reports/apidocs/index.html` |

## Tests

**Backend (37 tests, no external services).** The `test` profile (`src/test/resources/application-test.properties`) uses an in-memory H2 database in PostgreSQL mode and the same Flyway migrations as production, with a mocked `JavaMailSender`, so `./mvnw test` runs anywhere.

| Test class | What it covers |
|------------|----------------|
| `FinancialSummaryServiceTest` | Balance, exact decimal sums, inclusive 7-day window, 6-month series, expenses by category (fixed clock) |
| `security.LoginAttemptLimiterTest` | Lock after N failures, `Retry-After`, unlock after the period, reset on success, independent keys |
| `api.ApiIntegrationTest` | Through the real security chain: anonymous access rejected, forged `userId` cookie ignored, login/logout/session cookie, indistinguishable login failures, CSRF, validation and duplicates, transaction CRUD, cross-user isolation, ignored client `userId`, summary maths, categories, no internal details in errors |
| `api.AccountSecurityIntegrationTest` | Login lock (429), counter reset, sessions stored in the database by user id, password change revoking other sessions, reset flow (token single use, expiry, hashed storage, sessions ended), no mail for unknown addresses, e-mail verification and re-verification on e-mail change |
| `api.EmailVerificationRequiredIntegrationTest` | Login refused (403) until the e-mail is confirmed |
| `FinanceappApplicationTests` | The context starts and migrations validate |

**Frontend (33 tests).** `format.test.js` (amount parsing, dates without time-zone shifts, currency, cent arithmetic) plus component tests for `LoginPage`, `TransactionDialog` and the route guards. React Router is mocked in these tests (version 7 cannot be resolved by CRA's Jest 27) and Axios is mapped to its CommonJS build in `package.json`.

**End-to-end (`e2e/`, 31 checks).** A Playwright script drives Chrome against the running stack: registration, transaction CRUD with exact balances, filters, profile and password change, logout, route protection, login throttling, responsive overflow at tablet/phone widths, console errors, and an **axe-core** run (WCAG 2.0/2.1 A and AA) on every screen including dialogs. It fails on any serious or critical violation. It cannot replace manual screen-reader testing.

## Code conventions

- **Layering**: controller → service → repository, as described in [architecture.md](architecture.md). Controllers contain no business rules and no try/catch; throw a domain exception from `exception/` and let `GlobalExceptionHandler` answer.
- **Injection**: constructor injection only; no field `@Autowired`.
- **DTOs** are records with Bean Validation annotations and Portuguese, user-facing messages. Entities never leave the service layer.
- **Schema changes** go through a new Flyway migration (see [database.md](database.md)); entities must match it because Hibernate validates.
- **Money** is `BigDecimal` end to end. Never use `double`/`float` for amounts (in JavaScript, sum integer cents – see `toCents`).
- **Ownership**: any new query touching user data must be scoped by the owner id taken from `@AuthenticationPrincipal AuthenticatedUser`.
- **Logging**: SLF4J only; never log passwords, session ids or financial data. No `System.out`/`printStackTrace`.
- **JavaDoc**: document every public class and any public method whose behaviour, preconditions or exceptions are not obvious from its name. Explain *why* and the contract, not the implementation; skip trivial getters. Keep it in sync when behaviour changes.
- **Language**: code, comments and documentation in English; user-facing UI and API messages in Brazilian Portuguese.
- **Frontend**: functional components and hooks, API calls only through `src/services`, styling only through the tokens in `src/styles/tokens.css` (see [frontend.md](frontend.md)).

## Git workflow

- Branch from `main` (`feat/…`, `fix/…`, `docs/…`), keep changes focused.
- Write [Conventional Commits](https://www.conventionalcommits.org/) (`feat(ui): …`, `fix(security): …`, `docs(readme): …`, `test(backend): …`).
- Before opening a pull request run the backend tests, the frontend tests and the frontend build (table above), and update the documentation and `CHANGELOG.md` when behaviour changes.
- Never commit `.env` files or credentials.
