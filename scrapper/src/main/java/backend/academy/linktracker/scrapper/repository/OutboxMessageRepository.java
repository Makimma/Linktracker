package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxMessageRepository {

    OutboxMessage save(OutboxMessage message);

    List<OutboxMessage> claimBatch(Instant now, Instant lockedUntil, int limit);

    void markSent(UUID id, Instant now);

    void markFailed(UUID id, int maxAttempts, Instant nextAttemptAt, String error, Instant now);
}
