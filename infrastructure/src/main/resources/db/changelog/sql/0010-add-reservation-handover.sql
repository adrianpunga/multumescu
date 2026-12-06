ALTER TABLE multumescu.reservation_request
    DROP CONSTRAINT reservation_request_status_check,
    ADD CONSTRAINT reservation_request_status_check
        CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'DELIVERED'));

DROP INDEX multumescu.reservation_one_accepted_per_listing;
CREATE UNIQUE INDEX reservation_one_accepted_or_delivered_per_listing
    ON multumescu.reservation_request (listing_id) WHERE status IN ('ACCEPTED', 'DELIVERED');
