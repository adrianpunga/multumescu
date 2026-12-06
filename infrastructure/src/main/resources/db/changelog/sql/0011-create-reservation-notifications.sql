CREATE TABLE multumescu.reservation_notification (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id uuid NOT NULL REFERENCES multumescu.reservation_request(id) ON DELETE CASCADE,
    recipient_id uuid NOT NULL REFERENCES multumescu.app_user(id),
    event varchar(12) NOT NULL CHECK (event IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'DELIVERED')),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    read_at timestamptz
);

CREATE INDEX reservation_notification_inbox_idx
    ON multumescu.reservation_notification (recipient_id, created_at DESC, id DESC);
CREATE INDEX reservation_notification_request_idx
    ON multumescu.reservation_notification (request_id);
CREATE INDEX reservation_notification_unread_idx
    ON multumescu.reservation_notification (recipient_id) WHERE read_at IS NULL;
