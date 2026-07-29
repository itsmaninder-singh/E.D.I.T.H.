-- V2: UPI IDs + Transaction Engine tables (Phase 2).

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

-- Append-only audit trail per architecture doc §3 (transaction_events). Not written
-- to by application code until a later phase adds the explicit event-recording
-- service — table exists now so the migration history stays additive, never
-- requiring a later migration to retrofit columns onto live data.
CREATE TABLE transaction_events (
    id              UUID PRIMARY KEY,
    transaction_id  UUID NOT NULL,
    from_status     VARCHAR(32),
    to_status       VARCHAR(32) NOT NULL,
    occurred_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_txn_events_transaction FOREIGN KEY (transaction_id) REFERENCES transactions (id)
);

CREATE INDEX idx_txn_events_transaction_id ON transaction_events (transaction_id);
