ALTER TABLE multumescu.listing
    ADD COLUMN owner_id uuid NOT NULL,
    ADD CONSTRAINT fk_listing_owner FOREIGN KEY (owner_id) REFERENCES multumescu.app_user (id);

CREATE INDEX ix_listing_owner ON multumescu.listing (owner_id);
