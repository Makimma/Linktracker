package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.entities.BotNotificationDelivery;
import backend.academy.linktracker.bot.entities.BotNotificationDeliveryStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcBotNotificationDeliveryRepository implements BotNotificationDeliveryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    public void createPendingDeliveries(UUID eventId, List<Long> chatIds, Instant now) {
        String sql = """
            insert into bot_notification_delivery(
                event_id,
                chat_id,
                status,
                created_at,
                updated_at
            )
            values (
                :eventId,
                :chatId,
                'PENDING',
                :now,
                :now
            )
            on conflict (event_id, chat_id) do nothing
            """;

        SqlParameterSource[] params = chatIds.stream()
                .map(chatId -> new MapSqlParameterSource()
                        .addValue("eventId", eventId)
                        .addValue("chatId", chatId)
                        .addValue("now", toOffsetDateTime(now)))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(sql, params);
    }

    @Override
    public List<BotNotificationDelivery> claimDeliveries(
            UUID eventId, List<Long> chatIds, Instant now, Instant lockedUntil) {
        String sql = """
            with selected as (
                select event_id, chat_id
                from bot_notification_delivery
                where event_id = :eventId
                  and chat_id in (:chatIds)
                  and (
                    status in ('PENDING', 'FAILED')
                    or (status = 'PROCESSING' and locked_until < :now)
                  )
                for update skip locked
            )
            update bot_notification_delivery delivery
            set status = 'PROCESSING',
                attempts = delivery.attempts + 1,
                locked_until = :lockedUntil,
                updated_at = :now,
                last_error = null
            from selected
            where delivery.event_id = selected.event_id
              and delivery.chat_id = selected.chat_id
            returning delivery.event_id,
                      delivery.chat_id,
                      delivery.status,
                      delivery.attempts,
                      delivery.locked_until,
                      delivery.created_at,
                      delivery.updated_at,
                      delivery.sent_at,
                      delivery.last_error
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("eventId", eventId)
                .addValue("chatIds", chatIds)
                .addValue("now", toOffsetDateTime(now))
                .addValue("lockedUntil", toOffsetDateTime(lockedUntil));

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> mapDelivery(rs));
    }

    @Override
    public void markSent(UUID eventId, Long chatId, Instant sentAt) {
        jdbcTemplate.update(
                """
                update bot_notification_delivery
                set status = 'SENT',
                    sent_at = :sentAt,
                    locked_until = null,
                    updated_at = :sentAt,
                    last_error = null
                where event_id = :eventId
                  and chat_id = :chatId
                """,
                new MapSqlParameterSource()
                        .addValue("eventId", eventId)
                        .addValue("chatId", chatId)
                        .addValue("sentAt", toOffsetDateTime(sentAt)));
    }

    @Override
    public void markFailed(UUID eventId, Long chatId, String error, Instant updatedAt) {
        jdbcTemplate.update(
                """
                update bot_notification_delivery
                set status = 'FAILED',
                    locked_until = null,
                    updated_at = :updatedAt,
                    last_error = :lastError
                where event_id = :eventId
                  and chat_id = :chatId
                """,
                new MapSqlParameterSource()
                        .addValue("eventId", eventId)
                        .addValue("chatId", chatId)
                        .addValue("updatedAt", toOffsetDateTime(updatedAt))
                        .addValue("lastError", error));
    }

    private static BotNotificationDelivery mapDelivery(ResultSet rs) throws SQLException {
        return new BotNotificationDelivery(
                rs.getObject("event_id", UUID.class),
                rs.getLong("chat_id"),
                BotNotificationDeliveryStatus.valueOf(rs.getString("status")),
                rs.getInt("attempts"),
                toInstant(rs.getObject("locked_until", OffsetDateTime.class)),
                toInstant(rs.getObject("created_at", OffsetDateTime.class)),
                toInstant(rs.getObject("updated_at", OffsetDateTime.class)),
                toInstant(rs.getObject("sent_at", OffsetDateTime.class)),
                rs.getString("last_error"));
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }
}
