package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.OutboxEventType;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.entities.OutboxMessageStatus;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "sql", matchIfMissing = true)
public class JdbcOutboxMessageRepository implements OutboxMessageRepository {

    private static final String OUTBOX_MESSAGE_RETURNING = """
            returning id,
                      event_type,
                      message_key,
                      payload,
                      status,
                      attempts,
                      next_attempt_at,
                      locked_until,
                      created_at,
                      updated_at,
                      sent_at,
                      last_error
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    public OutboxMessage save(OutboxMessage message) {
        String sql = """
            insert into outbox_message(
                id,
                event_type,
                message_key,
                payload,
                status,
                attempts,
                next_attempt_at,
                locked_until,
                created_at,
                updated_at,
                sent_at,
                last_error
            )
            values (
                :id,
                :eventType,
                :messageKey,
                :payload,
                :status,
                :attempts,
                :nextAttemptAt,
                :lockedUntil,
                :createdAt,
                :updatedAt,
                :sentAt,
                :lastError
            )
            """ + OUTBOX_MESSAGE_RETURNING;

        return jdbcTemplate.queryForObject(sql, parameters(message), (rs, rowNum) -> mapMessage(rs));
    }

    @Override
    @Transactional
    public List<OutboxMessage> claimBatch(Instant now, Instant lockedUntil, int limit) {
        String sql = """
            update outbox_message
            set status = 'PROCESSING',
                locked_until = :lockedUntil,
                updated_at = :now
            where id in (
                select id
                from outbox_message
                where (
                    status = 'PENDING'
                    and next_attempt_at <= :now
                ) or (
                    status = 'PROCESSING'
                    and locked_until <= :now
                )
                order by created_at, id
                limit :limit
                for update skip locked
            )
            """ + OUTBOX_MESSAGE_RETURNING;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("now", toOffsetDateTime(now))
                .addValue("lockedUntil", toOffsetDateTime(lockedUntil))
                .addValue("limit", limit);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> mapMessage(rs));
    }

    @Override
    @Transactional
    public void markSent(UUID id, Instant now) {
        String sql = """
            update outbox_message
            set status = 'SENT',
                sent_at = :now,
                locked_until = null,
                updated_at = :now,
                last_error = null
            where id = :id
            """;

        jdbcTemplate.update(
                sql,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("now", toOffsetDateTime(now)));
    }

    @Override
    @Transactional
    public void markFailed(UUID id, int maxAttempts, Instant nextAttemptAt, String error, Instant now) {
        String sql = """
            update outbox_message
            set attempts = attempts + 1,
                status = case
                    when attempts + 1 >= :maxAttempts then 'FAILED'
                    else 'PENDING'
                end,
                next_attempt_at = :nextAttemptAt,
                locked_until = null,
                updated_at = :now,
                last_error = :error
            where id = :id
            """;

        jdbcTemplate.update(
                sql,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("maxAttempts", maxAttempts)
                        .addValue("nextAttemptAt", toOffsetDateTime(nextAttemptAt))
                        .addValue("error", error)
                        .addValue("now", toOffsetDateTime(now)));
    }

    private MapSqlParameterSource parameters(OutboxMessage message) {
        return new MapSqlParameterSource()
                .addValue("id", message.getId())
                .addValue("eventType", message.getEventType().name())
                .addValue("messageKey", message.getMessageKey())
                .addValue("payload", message.getPayload())
                .addValue("status", message.getStatus().name())
                .addValue("attempts", message.getAttempts())
                .addValue("nextAttemptAt", toOffsetDateTime(message.getNextAttemptAt()))
                .addValue("lockedUntil", toOffsetDateTime(message.getLockedUntil()))
                .addValue("createdAt", toOffsetDateTime(message.getCreatedAt()))
                .addValue("updatedAt", toOffsetDateTime(message.getUpdatedAt()))
                .addValue("sentAt", toOffsetDateTime(message.getSentAt()))
                .addValue("lastError", message.getLastError());
    }

    private OutboxMessage mapMessage(ResultSet rs) throws SQLException {
        return new OutboxMessage(
                rs.getObject("id", UUID.class),
                OutboxEventType.valueOf(rs.getString("event_type")),
                rs.getString("message_key"),
                rs.getString("payload"),
                OutboxMessageStatus.valueOf(rs.getString("status")),
                rs.getInt("attempts"),
                toInstant(rs.getObject("next_attempt_at", OffsetDateTime.class)),
                toInstant(rs.getObject("locked_until", OffsetDateTime.class)),
                toInstant(rs.getObject("created_at", OffsetDateTime.class)),
                toInstant(rs.getObject("updated_at", OffsetDateTime.class)),
                toInstant(rs.getObject("sent_at", OffsetDateTime.class)),
                rs.getString("last_error"));
    }

    private OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private Instant toInstant(OffsetDateTime offsetDateTime) {
        return offsetDateTime == null ? null : offsetDateTime.toInstant();
    }
}
