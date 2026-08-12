CREATE TABLE fraud_alerts (
    id              UUID PRIMARY KEY,
    wallet_id       UUID NOT NULL,
    rule_triggered  VARCHAR(255) NOT NULL,
    risk_score      INTEGER NOT NULL,
    resolved        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_fraud_alerts_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id)
);

CREATE INDEX idx_fraud_alerts_wallet_id ON fraud_alerts (wallet_id);
CREATE INDEX idx_fraud_alerts_created_at ON fraud_alerts (created_at);
