CREATE TABLE reconciliation_issues (
    id                UUID PRIMARY KEY,
    wallet_id         UUID NOT NULL,
    expected_balance  NUMERIC(19,2) NOT NULL,
    actual_balance    NUMERIC(19,2) NOT NULL,
    discrepancy       NUMERIC(19,2) NOT NULL,
    resolved          BOOLEAN NOT NULL DEFAULT FALSE,
    detected_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_reconciliation_issues_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id)
);

CREATE INDEX idx_reconciliation_issues_wallet_id ON reconciliation_issues (wallet_id);