# Database

PostgreSQL, accessed through Spring Data JPA / Hibernate. The schema below was read from a database created by the application (`\d` in `psql`) and matches the entities in `backend/src/main/java/com/financeapp/financeapp/models`.

```mermaid
erDiagram
    users ||--o{ transactions : "owns"
    users ||--o{ auth_tokens : "receives"
    categories ||--o{ transactions : "classifies"
    users {
        bigint id PK
        varchar50 username UK
        varchar100 email UK
        varchar255 password_hash
        boolean email_verified
        timestamp created_at
    }
    auth_tokens {
        bigint id PK
        bigint user_id FK
        varchar20 purpose "EMAIL_VERIFICATION | PASSWORD_RESET"
        varchar64 token_hash UK "SHA-256"
        timestamp expires_at
        timestamp used_at
        timestamp created_at
    }
    categories {
        bigint id PK
        varchar50 name
        varchar10 type "entrada | saida"
    }
    transactions {
        bigint id PK
        varchar100 title
        numeric15_2 amount
        timestamp date
        timestamp created_at
        bigint user_id FK
        bigint category_id FK
    }
```

## Tables

| Table | Entity | Notes |
|-------|--------|-------|
| `users` | `User` | `username` and `email` are unique. `password_hash` holds a BCrypt hash. New e-mails are stored trimmed and lower-cased (older rows may be mixed case; lookups ignore case). `email_verified` is `TRUE` for accounts that existed before migration V3. |
| `categories` | `Category` | Shared by all users. `type` is `entrada` (income) or `saida` (expense); use `Category.getTransactionType()` in code. |
| `transactions` | `Transaction` | `amount` is `NUMERIC(15,2)` and always positive; the sign is implied by the category. `date` is when the movement happened (no time zone), `created_at` when the row was inserted. Both foreign keys are `NOT NULL`. Index `idx_transactions_user_date (user_id, date)` supports the per-user listing. |
| `auth_tokens` | `AuthToken` | One-time e-mail verification / password reset tokens. Only the SHA-256 hash is stored; `used_at` is set when redeemed; rows are deleted with their user. |
| `spring_session`, `spring_session_attributes` | – (Spring Session) | Server-side HTTP sessions; `principal_name` is the user id. |
| `flyway_schema_history` | – (Flyway) | Applied migrations. |

IDs come from sequences (`user_sequence`, `category_sequence`, `transaction_sequence`, `auth_token_sequence`, allocation size 1).

### Monetary data

Amounts are `BigDecimal` in Java and `NUMERIC(15,2)` in PostgreSQL – exact decimal arithmetic, two fractional digits, up to 13 integer digits. Bean validation rejects amounts that are not positive or have more than two decimals before they reach the database.

### Referential integrity and transactions

- `transactions.user_id` and `transactions.category_id` are foreign keys; categories cannot be deleted while transactions reference them (the application never deletes categories).
- Service methods are `@Transactional` (read-only where they only read). Updates are applied to managed entities and flushed on commit; deletes are a single owner-scoped `DELETE` statement.
- Each transaction row is independent, so no pessimistic or optimistic locking is used; the balance is derived on demand and never stored, so concurrent writes cannot leave it inconsistent.

## Initialisation and migrations

The schema is owned by **Flyway** (`backend/src/main/resources/db/migration`), applied automatically at start-up. Hibernate runs with `ddl-auto=validate`: it never changes the schema and fails fast if the entities and the database disagree.

| Migration | Content |
|-----------|---------|
| `V1__baseline_schema.sql` | `users`, `categories`, `transactions`, their sequences and the `(user_id, date)` index – exactly what earlier versions created through `ddl-auto=update` |
| `V2__spring_session.sql` | Spring Session JDBC tables |
| `V3__email_verification_and_tokens.sql` | `users.email_verified` (existing users become verified) and `auth_tokens` |

- **New database**: all migrations run in order.
- **Database created by an earlier version** (tables already present, no history table): `spring.flyway.baseline-on-migrate=true` with `baseline-version=1` records the existing schema as V1 and then applies V2 and V3. This path was tested by creating a database with the original code, inserting a user and a transaction, and starting the current version against it: data and logins survived.
- **Changing the schema**: add `V<next>__description.sql`; never edit an applied migration (Flyway rejects checksum changes). Update the entity in the same change so validation passes.
- `CategorySeeder` inserts the 17 default categories, in this order, only if `categories` is empty: income `Salário`, `Bônus`, `Renda Extra`, `Investimentos`, `Venda de Produto`, `Reembolso`, `Presentes` (ids 1–7); expenses `Alimentação`, `Moradia`, `Transporte`, `Saúde`, `Lazer`, `Educação`, `Contas`, `Vestuário`, `Impostos e Taxas`, `Empréstimos e Financiamentos` (ids 8–17).
- Databases created by older versions also carry a unique constraint on `users.password_hash`. It is harmless (salted hashes never collide), is not part of V1 and can be dropped manually.

## Connecting

Defaults: `jdbc:postgresql://localhost:5432/financeapp`, with `DB_USERNAME` / `DB_PASSWORD` from the environment (override the URL with `DB_URL`). For local work, `docker compose up -d db` starts a matching PostgreSQL 16 container.

Automated tests do not need PostgreSQL: they use H2 in PostgreSQL compatibility mode (`backend/src/test/resources/application-test.properties`) and run the same Flyway migrations.
