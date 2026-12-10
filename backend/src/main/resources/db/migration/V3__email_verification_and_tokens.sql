-- Existing accounts are treated as verified; new accounts get an explicit value from the application.
ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE;

CREATE SEQUENCE auth_token_sequence START WITH 1 INCREMENT BY 1;

-- Single-use, expiring tokens for e-mail verification and password reset. Only a SHA-256 hash is stored.
CREATE TABLE auth_tokens (
    id         BIGINT       NOT NULL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    VARCHAR(20)  NOT NULL,
    token_hash VARCHAR(64)  NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    used_at    TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_auth_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX idx_auth_tokens_user_purpose ON auth_tokens (user_id, purpose);
