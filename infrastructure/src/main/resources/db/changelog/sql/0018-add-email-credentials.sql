CREATE TABLE multumescu.email_credential (
    email varchar(254) PRIMARY KEY,
    account_id uuid UNIQUE REFERENCES multumescu.app_user(id),
    password_hash text NOT NULL,
    verification_hash text UNIQUE,
    verification_expires_at timestamptz,
    reset_hash text UNIQUE,
    reset_expires_at timestamptz
);