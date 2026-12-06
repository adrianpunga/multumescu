ALTER TABLE multumescu.email_credential
    ADD COLUMN session_version bigint NOT NULL DEFAULT 0;

