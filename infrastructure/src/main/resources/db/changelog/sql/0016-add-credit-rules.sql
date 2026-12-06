ALTER TABLE multumescu.app_user ADD COLUMN administrator boolean NOT NULL DEFAULT false;

CREATE TABLE multumescu.credit_rules (
    singleton boolean PRIMARY KEY CHECK (singleton),
    publication_enabled boolean NOT NULL DEFAULT true,
    publication_amount integer CHECK (publication_amount >= 0),
    welcome_enabled boolean NOT NULL DEFAULT false,
    welcome_amount integer NOT NULL DEFAULT 0 CHECK (welcome_amount >= 0)
);
INSERT INTO multumescu.credit_rules (singleton) VALUES (true);

CREATE TABLE multumescu.credit_rule_change (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    changed_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    previous_rules text NOT NULL,
    new_rules text NOT NULL
);