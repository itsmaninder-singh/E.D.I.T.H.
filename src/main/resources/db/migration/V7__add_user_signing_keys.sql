CREATE TABLE user_signing_keys (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    public_key  TEXT NOT NULL,
    algorithm   VARCHAR(64) NOT NULL DEFAULT 'EC-secp256r1',
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_user_signing_keys_user_id UNIQUE (user_id),
    CONSTRAINT fk_user_signing_keys_user FOREIGN KEY (user_id) REFERENCES users (id)
);
