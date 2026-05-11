CREATE TABLE bot_notification_delivery (
    event_id uuid NOT NULL,
    chat_id bigint NOT NULL,
    status text NOT NULL,
    attempts int NOT NULL DEFAULT 0,
    locked_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    sent_at timestamptz,
    last_error text,
    PRIMARY KEY (event_id, chat_id),
    CONSTRAINT chk_bot_notification_delivery_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'SENT', 'FAILED')),
    CONSTRAINT chk_bot_notification_delivery_attempts
        CHECK (attempts >= 0)
);

CREATE INDEX idx_bot_notification_delivery_ready
    ON bot_notification_delivery(status, updated_at, event_id, chat_id)
    WHERE status IN ('PENDING', 'PROCESSING', 'FAILED');
