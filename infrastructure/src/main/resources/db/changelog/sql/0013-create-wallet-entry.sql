CREATE TABLE multumescu.wallet_entry (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    amount bigint NOT NULL CHECK (amount <> 0),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX wallet_entry_account_history_idx
    ON multumescu.wallet_entry (account_id, created_at DESC, id DESC);
