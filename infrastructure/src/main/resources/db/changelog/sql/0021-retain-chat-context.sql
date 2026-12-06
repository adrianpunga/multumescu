ALTER TABLE multumescu.chat_conversation
    ADD COLUMN snapshot_title varchar(160),
    ADD COLUMN snapshot_price bigint;

UPDATE multumescu.chat_conversation c
SET snapshot_title = l.title, snapshot_price = l.price_credits
FROM multumescu.listing l WHERE l.id = c.listing_id;

ALTER TABLE multumescu.chat_conversation
    ALTER COLUMN snapshot_title SET NOT NULL,
    ALTER COLUMN snapshot_price SET NOT NULL,
    ADD CONSTRAINT chat_snapshot_price_check CHECK (snapshot_price >= 0),
    DROP CONSTRAINT chat_conversation_listing_id_fkey;

