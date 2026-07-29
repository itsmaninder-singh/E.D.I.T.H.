-- V1: users and wallets — Phase 1 foundation tables.
-- Matches the Database Design section (§3) of the architecture document.

CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    status          VARCHAR(32)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE INDEX idx_users_status ON users (status);

CREATE TABLE wallets (
    id                  UUID PRIMARY KEY,
    user_id             UUID NOT NULL,
    balance             NUMERIC(19,2) NOT NULL DEFAULT 0,
    daily_limit         NUMERIC(19,2) NOT NULL,
    spent_today         NUMERIC(19,2) NOT NULL DEFAULT 0,
    spent_today_date    DATE NOT NULL,
    status              VARCHAR(32) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_wallets_user_id UNIQUE (user_id),
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_wallets_balance_nonneg CHECK (balance >= 0),
    CONSTRAINT chk_wallets_daily_limit_positive CHECK (daily_limit > 0)
);

CREATE INDEX idx_wallets_status ON wallets (status);
