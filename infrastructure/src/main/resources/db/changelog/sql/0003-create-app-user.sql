CREATE TABLE multumescu.app_user (
    id uuid NOT NULL,
    identity_issuer text NOT NULL,
    identity_subject text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_app_user PRIMARY KEY (id),
    CONSTRAINT uq_app_user_external_identity UNIQUE (identity_issuer, identity_subject)
);
