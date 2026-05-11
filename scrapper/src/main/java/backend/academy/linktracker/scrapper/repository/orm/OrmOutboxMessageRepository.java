package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
public class OrmOutboxMessageRepository implements OutboxMessageRepository {

    private final JpaOutboxMessageStorageRepository jpaOutboxMessageStorageRepository;
    private final EntityManager entityManager;

    @Override
    public OutboxMessage save(OutboxMessage message) {
        return jpaOutboxMessageStorageRepository.save(message);
    }

    @Override
    @SuppressWarnings("unchecked")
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
            returning *
            """;

        return entityManager
                .createNativeQuery(sql, OutboxMessage.class)
                .setParameter("lockedUntil", lockedUntil)
                .setParameter("now", now)
                .setParameter("limit", limit)
                .getResultList();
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

        entityManager
                .createNativeQuery(sql)
                .setParameter("id", id)
                .setParameter("now", now)
                .executeUpdate();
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

        entityManager
                .createNativeQuery(sql)
                .setParameter("id", id)
                .setParameter("maxAttempts", maxAttempts)
                .setParameter("nextAttemptAt", nextAttemptAt)
                .setParameter("error", error)
                .setParameter("now", now)
                .executeUpdate();
    }
}
