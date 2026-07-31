CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    status          VARCHAR(32)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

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

CREATE TABLE upi_ids (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    vpa         VARCHAR(255) NOT NULL,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_upi_ids_vpa UNIQUE (vpa),
    CONSTRAINT fk_upi_ids_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_upi_ids_user_id ON upi_ids (user_id);

CREATE TABLE transactions (
    id                  UUID PRIMARY KEY,
    idempotency_key     VARCHAR(255) NOT NULL,
    sender_wallet_id    UUID NOT NULL,
    receiver_wallet_id  UUID NOT NULL,
    amount              NUMERIC(19,2) NOT NULL,
    status              VARCHAR(32) NOT NULL,
    failure_reason      VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL,
    settled_at          TIMESTAMPTZ,
    CONSTRAINT uq_txn_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT fk_txn_sender FOREIGN KEY (sender_wallet_id) REFERENCES wallets (id),
    CONSTRAINT fk_txn_receiver FOREIGN KEY (receiver_wallet_id) REFERENCES wallets (id),
    CONSTRAINT chk_txn_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_txn_sender_ne_receiver CHECK (sender_wallet_id <> receiver_wallet_id)
);

CREATE INDEX idx_txn_sender_created ON transactions (sender_wallet_id, created_at);
CREATE INDEX idx_txn_receiver_created ON transactions (receiver_wallet_id, created_at);
CREATE INDEX idx_txn_status ON transactions (status);
