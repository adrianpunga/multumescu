CREATE TABLE multumescu.reservation_request (
    id uuid PRIMARY KEY,
    listing_id uuid NOT NULL REFERENCES multumescu.listing(id) ON DELETE CASCADE,
    requester_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    status varchar(12) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED')),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX reservation_one_accepted_per_listing
    ON multumescu.reservation_request (listing_id) WHERE status = 'ACCEPTED';
CREATE UNIQUE INDEX reservation_one_pending_per_requester
    ON multumescu.reservation_request (listing_id, requester_id) WHERE status = 'PENDING';
CREATE INDEX reservation_request_listing_idx ON multumescu.reservation_request (listing_id);
CREATE INDEX reservation_request_requester_idx ON multumescu.reservation_request (requester_id);
