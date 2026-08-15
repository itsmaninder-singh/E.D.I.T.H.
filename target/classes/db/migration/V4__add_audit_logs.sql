CREATE TABLE audit_logs (
    id           UUID PRIMARY KEY,
    actor_id     UUID,
    action       VARCHAR(64) NOT NULL,
    entity_type  VARCHAR(64) NOT NULL,
    entity_id    VARCHAR(255) NOT NULL,
    metadata     VARCHAR(500),
    occurred_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_logs_occurred_at ON audit_logs (occurred_at);
CREATE INDEX idx_audit_logs_actor_id ON audit_logs (actor_id);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
