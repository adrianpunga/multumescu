ALTER TABLE multumescu.app_user
    ADD COLUMN identity_email varchar(254),
    ADD COLUMN first_name varchar(100),
    ADD COLUMN last_name varchar(100),
    ADD COLUMN phone varchar(40),
    ADD COLUMN street varchar(160),
    ADD COLUMN street_number varchar(30),
    ADD COLUMN address_locality varchar(120),
    ADD COLUMN address_details varchar(200),
    ADD COLUMN profile_reward_awarded boolean NOT NULL DEFAULT false;

ALTER TABLE multumescu.credit_rules
    ADD COLUMN profile_enabled boolean NOT NULL DEFAULT true,
    ADD COLUMN profile_amount integer NOT NULL DEFAULT 10 CHECK (profile_amount >= 0);