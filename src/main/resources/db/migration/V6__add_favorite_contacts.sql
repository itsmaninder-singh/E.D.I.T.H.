CREATE TABLE favorite_contacts (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    vpa         VARCHAR(255) NOT NULL,
    nickname    VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_favorite_contacts_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_favorite_contacts_user_vpa UNIQUE (user_id, vpa)
);

CREATE INDEX idx_favorite_contacts_user_id ON favorite_contacts (user_id);
