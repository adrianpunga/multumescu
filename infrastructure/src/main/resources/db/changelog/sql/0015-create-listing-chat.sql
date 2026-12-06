CREATE TABLE multumescu.chat_conversation (
    id uuid PRIMARY KEY,
    listing_id uuid NOT NULL REFERENCES multumescu.listing(id) ON DELETE CASCADE,
    owner_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    interested_user_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (listing_id, interested_user_id),
    CHECK (owner_id <> interested_user_id)
);

CREATE INDEX chat_conversation_owner_idx ON multumescu.chat_conversation (owner_id);
CREATE INDEX chat_conversation_interested_user_idx
    ON multumescu.chat_conversation (interested_user_id);

CREATE TABLE multumescu.chat_message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id uuid NOT NULL REFERENCES multumescu.chat_conversation(id) ON DELETE CASCADE,
    sender_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    body text NOT NULL CHECK (char_length(btrim(body)) BETWEEN 1 AND 2000),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (conversation_id, id)
);

CREATE TABLE multumescu.chat_read_state (
    conversation_id uuid NOT NULL REFERENCES multumescu.chat_conversation(id) ON DELETE CASCADE,
    account_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    last_read_message_id bigint NOT NULL,
    PRIMARY KEY (conversation_id, account_id),
    FOREIGN KEY (conversation_id, last_read_message_id)
        REFERENCES multumescu.chat_message(conversation_id, id) ON DELETE CASCADE
);
