CREATE TABLE multumescu.listing (
    id uuid CONSTRAINT pk_listing PRIMARY KEY,
    title varchar(160) NOT NULL,
    description varchar(5000) NOT NULL,
    category varchar(80) NOT NULL,
    item_condition varchar(20) NOT NULL,
    price_credits bigint NOT NULL,
    locality varchar(120) NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT ck_listing_title CHECK (length(btrim(title)) > 0),
    CONSTRAINT ck_listing_description CHECK (length(btrim(description)) > 0),
    CONSTRAINT ck_listing_category CHECK (length(btrim(category)) > 0),
    CONSTRAINT ck_listing_locality CHECK (length(btrim(locality)) > 0),
    CONSTRAINT ck_listing_price CHECK (price_credits >= 0),
    CONSTRAINT ck_listing_version CHECK (version >= 0),
    CONSTRAINT ck_listing_condition CHECK (item_condition IN ('NEW', 'LIKE_NEW', 'GOOD', 'FAIR', 'NEEDS_REPAIR'))
);
CREATE INDEX ix_listing_created_at_id ON multumescu.listing (created_at DESC, id ASC);
