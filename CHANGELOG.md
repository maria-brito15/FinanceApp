# Changelog

Format based on [Keep a Changelog](https://keepachangelog.com/). The project has no tagged releases yet.

## [Unreleased]

### Security
- Replaced the forgeable plain `userId` cookie with an `HttpOnly`, `SameSite=Lax` server-side session; the session id is rotated on login and invalidated on logout.
- `/api/**` now requires authentication (it was `permitAll`), and every transaction operation is scoped to the logged-in user. Previously any caller could read, edit or delete any user's transactions and create transactions for any `userId`.
- Enabled CSRF protection (double-submit cookie) and restricted CORS to the configured origins (`CORS_ALLOWED_ORIGINS`).
- Login failures no longer reveal whether an e-mail exists; unexpected errors no longer expose messages or stack traces; removed `printStackTrace`/`System.out` logging; SQL logging is off by default.
- Removed Spring Boot's auto-generated default user and anonymous session creation.

### Changed
- Money maths (balance, weekly totals) moved from the browser (floating point) to the backend (`BigDecimal`); added a monthly series and expenses-by-category to `GET /api/transactions/summary`.
- Transaction amounts must be greater than zero with at most two decimals; passwords must have 8–72 characters; e-mails are normalised to lower case.
- Transaction responses include `categoryName` and `type`; `GET /api/categories` replaces hard-coded category ids in the client.
- Backend restructured: records with Bean Validation, domain exceptions and a global error handler, constructor injection, lazy associations with an entity graph, `TransactionType` enum.
- Replaced the Bootstrap-based interface (an undeclared dependency that broke clean builds) with a token-based design system, an app shell with sidebar/drawer navigation, a redesigned dashboard with charts, a filterable transaction history with edit/delete, accessible dialogs and toast feedback.
- Springdoc upgraded to 2.8.9 for Spring Boot 3.5 compatibility; `mvnw` is now executable.

### Added
- Automated tests: 22 backend (H2, no external database) and 19 frontend.
- Documentation: README rewrite, `docs/` (architecture, database, API reference, development, frontend), `CONTRIBUTING.md`, `.env.example` files, development `docker-compose.yml`, JavaDoc across the backend (`./mvnw javadoc:javadoc`).
