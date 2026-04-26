CREATE TABLE outbox_message (
    id uuid PRIMARY KEY,
    event_type text NOT NULL,
    message_key text NOT NULL,
    payload text NOT NULL,
    status text NOT NULL,
    attempts int NOT NULL DEFAULT 0,
    next_attempt_at timestamptz NOT NULL DEFAULT now(),
    locked_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    sent_at timestamptz,
    last_error text,
    CONSTRAINT chk_outbox_message_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'SENT', 'FAILED')),
    CONSTRAINT chk_outbox_message_attempts
        CHECK (attempts >= 0)
);

CREATE INDEX idx_outbox_message_ready
    ON outbox_message(status, next_attempt_at, created_at, id)
    WHERE status IN ('PENDING', 'PROCESSING');
