# Contributing

Thanks for helping improve FinanceApp. The day-to-day details (commands, conventions, tests) are in [docs/development.md](docs/development.md); this page is the short version.

1. **Set up** following the [README](README.md) (database, `.env`, `npm ci`).
2. **Branch** from `main` using a descriptive name (`feat/…`, `fix/…`, `docs/…`).
3. **Keep changes focused** and follow the layering and conventions in [docs/architecture.md](docs/architecture.md) and [docs/development.md](docs/development.md): thin controllers, business rules in services, `BigDecimal` for money, owner-scoped queries, tokens for styling.
4. **Test**: add or update tests for changed behaviour, then run
   ```bash
   cd backend && ./mvnw test
   cd frontend && CI=true npm test -- --watchAll=false && CI=true npm run build
   # UI changes: start the stack and run the browser checks
   cd e2e && npm install && node run.mjs
   ```
   Schema changes need a new Flyway migration (see [docs/database.md](docs/database.md)).
5. **Document**: update JavaDoc, the relevant file in `docs/`, the README when setup or features change, and add a line to [CHANGELOG.md](CHANGELOG.md).
6. **Commit** with [Conventional Commits](https://www.conventionalcommits.org/) (`feat(ui): …`, `fix(security): …`) and open a pull request describing what changed and how you verified it.

Security-sensitive changes (authentication, sessions, authorization, CSRF) deserve extra care: describe the threat you are addressing and add a test that fails without the change. Never commit credentials or `.env` files.
