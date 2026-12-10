-- Baseline: the schema originally created by Hibernate (ddl-auto=update).
-- Databases that already contain these tables are baselined at version 1 and skip this file.
CREATE SEQUENCE user_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE category_sequence START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE transaction_sequence START WITH 1 INCREMENT BY 1;

CREATE TABLE users (
    id            BIGINT       NOT NULL PRIMARY KEY,
    created_at    TIMESTAMP(6) NOT NULL,
    email         VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE categories (
    id   BIGINT      NOT NULL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    type VARCHAR(10) NOT NULL
);

CREATE TABLE transactions (
    id          BIGINT         NOT NULL PRIMARY KEY,
    amount      NUMERIC(15, 2) NOT NULL,
    created_at  TIMESTAMP(6)   NOT NULL,
    date        TIMESTAMP(6)   NOT NULL,
    title       VARCHAR(100)   NOT NULL,
    category_id BIGINT         NOT NULL REFERENCES categories (id),
    user_id     BIGINT         NOT NULL REFERENCES users (id)
);

CREATE INDEX idx_transactions_user_date ON transactions (user_id, date);
