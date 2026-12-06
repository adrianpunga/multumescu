CREATE TABLE multumescu.listing_photo (
    id uuid NOT NULL,
    listing_id uuid NOT NULL,
    position integer NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_listing_photo PRIMARY KEY (id),
    CONSTRAINT fk_listing_photo_listing
        FOREIGN KEY (listing_id) REFERENCES multumescu.listing (id) ON DELETE CASCADE,
    CONSTRAINT uq_listing_photo_position UNIQUE (listing_id, position) DEFERRABLE INITIALLY IMMEDIATE,
    CONSTRAINT ck_listing_photo_position CHECK (position >= 0)
);
