ALTER TABLE multumescu.wallet_entry
    ADD COLUMN operation varchar(24) NOT NULL DEFAULT 'LEGACY',
    ADD COLUMN reference_id uuid,
    ADD COLUMN listing_id uuid,
    ADD COLUMN reference_title varchar(160),
    ADD CONSTRAINT wallet_entry_operation_check CHECK (operation IN
        ('LEGACY', 'PUBLICATION_REWARD', 'PROFILE_REWARD', 'WELCOME_REWARD', 'PURCHASE', 'SALE', 'REFUND'));

CREATE UNIQUE INDEX wallet_entry_operation_reference_idx
    ON multumescu.wallet_entry (account_id, operation, reference_id)
    WHERE reference_id IS NOT NULL;

