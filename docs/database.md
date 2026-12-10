# Database

PostgreSQL, accessed through Spring Data JPA / Hibernate. The schema below was read from a database created by the application (`\d` in `psql`) and matches the entities in `backend/src/main/java/com/financeapp/financeapp/models`.

```mermaid
erDiagram
    users ||--o{ transactions : "owns"
    categories ||--o{ transactions : "classifies"
    users {
        bigint id PK
        varchar50 username UK
        varchar100 email UK
        varchar255 password_hash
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
| `users` | `User` | `username` and `email` are unique. `password_hash` holds a BCrypt hash. E-mails are stored trimmed and lower-cased. |
| `categories` | `Category` | Shared by all users. `type` is `entrada` (income) or `saida` (expense); use `Category.getTransactionType()` in code. |
| `transactions` | `Transaction` | `amount` is `NUMERIC(15,2)` and always positive; the sign is implied by the category. `date` is when the movement happened (no time zone), `created_at` when the row was inserted. Both foreign keys are `NOT NULL`. Index `idx_transactions_user_date (user_id, date)` supports the per-user listing. |

IDs come from sequences (`user_sequence`, `category_sequence`, `transaction_sequence`, allocation size 1).

### Monetary data

Amounts are `BigDecimal` in Java and `NUMERIC(15,2)` in PostgreSQL – exact decimal arithmetic, two fractional digits, up to 13 integer digits. Bean validation rejects amounts that are not positive or have more than two decimals before they reach the database.

### Referential integrity and transactions

- `transactions.user_id` and `transactions.category_id` are foreign keys; categories cannot be deleted while transactions reference them (the application never deletes categories).
- Service methods are `@Transactional` (read-only where they only read). Updates are applied to managed entities and flushed on commit; deletes are a single owner-scoped `DELETE` statement.
- Each transaction row is independent, so no pessimistic or optimistic locking is used; the balance is derived on demand and never stored, so concurrent writes cannot leave it inconsistent.

## Initialisation and migrations

- `spring.jpa.hibernate.ddl-auto=update`: Hibernate creates missing tables, columns, sequences and indexes on start-up. It never drops or renames anything, which means schema changes that need that (for example removing a column) must be made by hand.
- `CategorySeeder` inserts the 17 default categories, in this order, only if `categories` is empty: income `Salário`, `Bônus`, `Renda Extra`, `Investimentos`, `Venda de Produto`, `Reembolso`, `Presentes` (ids 1–7); expenses `Alimentação`, `Moradia`, `Transporte`, `Saúde`, `Lazer`, `Educação`, `Contas`, `Vestuário`, `Impostos e Taxas`, `Empréstimos e Financiamentos` (ids 8–17).
- There is **no migration tool**. Flyway or Liquibase is the recommended next step before any production use.
- Databases created by older versions of the application also carry a unique constraint on `users.password_hash`. It is harmless (salted hashes never collide) and is no longer declared in the entity; it can be dropped manually.

## Connecting

Defaults: `jdbc:postgresql://localhost:5432/financeapp`, with `DB_USERNAME` / `DB_PASSWORD` from the environment (override the URL with `DB_URL`). For local work, `docker compose up -d db` starts a matching PostgreSQL 16 container.

Automated tests do not need PostgreSQL: they use H2 in PostgreSQL compatibility mode (`backend/src/test/resources/application-test.properties`).
