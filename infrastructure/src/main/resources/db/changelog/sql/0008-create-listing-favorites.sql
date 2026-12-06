CREATE TABLE multumescu.listing_favorite (
    account_id uuid NOT NULL REFERENCES multumescu.app_user(id) ON DELETE CASCADE,
    listing_id uuid NOT NULL REFERENCES multumescu.listing(id) ON DELETE CASCADE,
    saved_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (account_id, listing_id)
);

CREATE INDEX listing_favorite_account_saved_idx
    ON multumescu.listing_favorite (account_id, saved_at DESC, listing_id);
CREATE INDEX listing_favorite_listing_idx ON multumescu.listing_favorite (listing_id);
