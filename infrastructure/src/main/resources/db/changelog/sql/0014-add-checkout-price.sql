ALTER TABLE multumescu.reservation_request
    ADD COLUMN purchase_price bigint CHECK (purchase_price >= 0);
