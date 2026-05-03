\set ON_ERROR_STOP on

BEGIN;

WITH settings AS (
    SELECT
        :'chat_id_start'::bigint AS chat_id_start,
        :'chats_count'::integer AS chats_count
),
generated_chats AS (
    SELECT generate_series(
        settings.chat_id_start,
        settings.chat_id_start + settings.chats_count - 1
    ) AS chat_id
    FROM settings
)
INSERT INTO telegram_chat(chat_id)
SELECT chat_id
FROM generated_chats
ON CONFLICT (chat_id) DO NOTHING;

WITH settings AS (
    SELECT
        :'chat_id_start'::bigint AS chat_id_start,
        :'chats_count'::integer AS chats_count,
        :'links_per_chat'::integer AS links_per_chat
),
generated_links AS (
    SELECT
        chat_id,
        link_no,
        'https://load-test.local/chat-' || chat_id || '/link-' || lpad(link_no::text, 3, '0') AS url
    FROM settings
    CROSS JOIN LATERAL generate_series(
        settings.chat_id_start,
        settings.chat_id_start + settings.chats_count - 1
    ) AS chat_id
    CROSS JOIN LATERAL generate_series(1, settings.links_per_chat) AS link_no
)
INSERT INTO link(url, last_updated_at)
SELECT url, now()
FROM generated_links
ON CONFLICT (url) DO NOTHING;

WITH settings AS (
    SELECT
        :'chat_id_start'::bigint AS chat_id_start,
        :'chats_count'::integer AS chats_count,
        :'links_per_chat'::integer AS links_per_chat
),
generated_links AS (
    SELECT
        chat_id,
        link_no,
        'https://load-test.local/chat-' || chat_id || '/link-' || lpad(link_no::text, 3, '0') AS url
    FROM settings
    CROSS JOIN LATERAL generate_series(
        settings.chat_id_start,
        settings.chat_id_start + settings.chats_count - 1
    ) AS chat_id
    CROSS JOIN LATERAL generate_series(1, settings.links_per_chat) AS link_no
)
INSERT INTO subscription(chat_id, link_id)
SELECT generated_links.chat_id, link.id
FROM generated_links
JOIN link ON link.url = generated_links.url
ON CONFLICT (chat_id, link_id) DO NOTHING;

COMMIT;

ANALYZE telegram_chat;
ANALYZE link;
ANALYZE subscription;

WITH settings AS (
    SELECT
        :'chat_id_start'::bigint AS chat_id_start,
        :'chats_count'::integer AS chats_count
)
SELECT 'telegram_chat' AS table_name, count(*) AS rows_count
FROM telegram_chat, settings
WHERE chat_id BETWEEN settings.chat_id_start AND settings.chat_id_start + settings.chats_count - 1
UNION ALL
SELECT 'link' AS table_name, count(*) AS rows_count
FROM link
WHERE url LIKE 'https://load-test.local/chat-%/link-%'
UNION ALL
SELECT 'subscription' AS table_name, count(*) AS rows_count
FROM subscription
JOIN link ON link.id = subscription.link_id
WHERE link.url LIKE 'https://load-test.local/chat-%/link-%'
ORDER BY table_name;
