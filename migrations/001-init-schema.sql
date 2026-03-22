CREATE TABLE tag (
    id bigserial PRIMARY KEY,
    name text NOT NULL UNIQUE CHECK (char_length(name) <= 64)
);

CREATE TABLE link (
    id bigserial PRIMARY KEY,
    url text NOT NULL UNIQUE,
    last_updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE telegram_chat (
    chat_id bigint PRIMARY KEY
);

CREATE TABLE track_session (
    chat_id bigint PRIMARY KEY,
    step text NOT NULL CHECK (char_length(step) <= 32),
    link_url text,
    CONSTRAINT fk_track_session_chat
        FOREIGN KEY (chat_id) REFERENCES telegram_chat(chat_id)
        ON DELETE CASCADE
);

CREATE TABLE subscription (
    id bigserial PRIMARY KEY,
    chat_id bigint NOT NULL,
    link_id bigint NOT NULL,
    CONSTRAINT fk_subscription_chat
        FOREIGN KEY (chat_id) REFERENCES telegram_chat(chat_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_subscription_link
        FOREIGN KEY (link_id) REFERENCES link(id)
        ON DELETE CASCADE,
    CONSTRAINT uq_subscription_chat_link UNIQUE (chat_id, link_id)
);

CREATE TABLE subscription_tag (
    subscription_id bigint NOT NULL,
    tag_id bigint NOT NULL,
    CONSTRAINT fk_subscription_tag_subscription
        FOREIGN KEY (subscription_id) REFERENCES subscription(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_subscription_tag_tag
        FOREIGN KEY (tag_id) REFERENCES tag(id)
        ON DELETE CASCADE,
    CONSTRAINT uq_subscription_tag UNIQUE (subscription_id, tag_id)
);

CREATE INDEX idx_subscription_chat_id ON subscription(chat_id);
CREATE INDEX idx_subscription_link_id ON subscription(link_id);
CREATE INDEX idx_link_last_updated_at ON link(last_updated_at);
