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
| Generate JavaDoc | `cd backend && ./mvnw javadoc:javadoc` → `backend/target/reports/apidocs/index.html` |

## Tests

**Backend (22 tests, no external services).** The `test` profile (`src/test/resources/application-test.properties`) points JPA at an in-memory H2 database in PostgreSQL mode, so `./mvnw test` runs anywhere.

| Test class | What it covers |
|------------|----------------|
| `FinancialSummaryServiceTest` (unit, fixed clock, mocked repository) | Balance, exact decimal sums (`0.10 + 0.20 = 0.30`), inclusive 7-day window, 6-month series, expenses by category |
| `api.ApiIntegrationTest` (`@SpringBootTest` + MockMvc through the real security chain) | Anonymous access rejected, forged `userId` cookie ignored, login/logout/session behaviour, `HttpOnly` cookie, indistinguishable login failures, CSRF enforcement, registration validation and duplicates, profile conflicts, transaction CRUD, cross-user isolation (read/update/delete → 404), ignored client `userId`, amount validation, summary maths, category list, no internal details in errors |
| `FinanceappApplicationTests` | The application context starts |

**Frontend (19 tests).** `src/utils/format.test.js` covers amount parsing, date handling without time-zone shifts, currency formatting and exact cent arithmetic. There are no automated component or end-to-end tests; the UI was verified manually in a browser against a real PostgreSQL database (see the changelog).

## Code conventions

- **Layering**: controller → service → repository, as described in [architecture.md](architecture.md). Controllers contain no business rules and no try/catch; throw a domain exception from `exception/` and let `GlobalExceptionHandler` answer.
- **Injection**: constructor injection only; no field `@Autowired`.
- **DTOs** are records with Bean Validation annotations and Portuguese, user-facing messages. Entities never leave the service layer.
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
