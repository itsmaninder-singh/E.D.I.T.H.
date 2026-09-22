CREATE TABLE wallet_events (
    id              UUID PRIMARY KEY,
    wallet_id       UUID NOT NULL,
    event_type      VARCHAR(16) NOT NULL,
    amount          NUMERIC(19,2) NOT NULL,
    balance_after   NUMERIC(19,2) NOT NULL,
    transaction_id  UUID,
    occurred_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_wallet_events_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id),
    CONSTRAINT chk_wallet_events_type CHECK (event_type IN ('CREDIT', 'DEBIT'))
);

CREATE INDEX idx_wallet_events_wallet_id ON wallet_events (wallet_id, occurred_at DESC);