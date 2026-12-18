CREATE TABLE multumescu.spring_session (
    primary_id char(36) PRIMARY KEY,
    session_id char(36) NOT NULL UNIQUE,
    creation_time bigint NOT NULL,
    last_access_time bigint NOT NULL,
    max_inactive_interval integer NOT NULL,
    expiry_time bigint NOT NULL,
    principal_name varchar(100)
);

CREATE INDEX spring_session_expiry_idx ON multumescu.spring_session (expiry_time);
CREATE INDEX spring_session_principal_idx ON multumescu.spring_session (principal_name);

CREATE TABLE multumescu.spring_session_attributes (
    session_primary_id char(36) NOT NULL REFERENCES multumescu.spring_session(primary_id) ON DELETE CASCADE,
    attribute_name varchar(200) NOT NULL,
    attribute_bytes bytea NOT NULL,
    PRIMARY KEY (session_primary_id, attribute_name)
);

CREATE TABLE multumescu.authentication_attempt (
    bucket_key text PRIMARY KEY,
    attempts integer NOT NULL,
    expires_at timestamptz NOT NULL
);
CREATE INDEX authentication_attempt_expiry_idx ON multumescu.authentication_attempt (expires_at);

CREATE FUNCTION multumescu.notify_chat_message() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE recipient uuid;
BEGIN
    SELECT CASE WHEN owner_id = NEW.sender_id THEN interested_user_id ELSE owner_id END
      INTO STRICT recipient
      FROM multumescu.chat_conversation
     WHERE id = NEW.conversation_id;
    PERFORM pg_notify('multumescu_chat', recipient::text || ':' || NEW.conversation_id::text);
    RETURN NEW;
END;
$$;

CREATE TRIGGER notify_chat_message AFTER INSERT ON multumescu.chat_message
FOR EACH ROW EXECUTE FUNCTION multumescu.notify_chat_message();

CREATE FUNCTION multumescu.notify_credential_version() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    PERFORM pg_notify('multumescu_chat', NEW.account_id::text);
    RETURN NEW;
END;
$$;

CREATE TRIGGER notify_credential_version AFTER UPDATE OF session_version ON multumescu.email_credential
FOR EACH ROW WHEN (NEW.account_id IS NOT NULL AND NEW.session_version IS DISTINCT FROM OLD.session_version)
EXECUTE FUNCTION multumescu.notify_credential_version();
