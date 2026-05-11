package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.entities.OutboxEventType;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.entities.OutboxMessageStatus;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class OutboxMessageRepositoryTestBase extends IntegrationRepositoryTestBase {

    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    private static final Instant LOCKED_UNTIL = Instant.parse("2026-03-10T12:01:00Z");

    @Autowired
    protected OutboxMessageRepository outboxMessageRepository;

    @Test
    void save_whenMessageIsValid_thenPersistsMessage() {
        OutboxMessage saved = outboxMessageRepository.save(message("1", NOW));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEventType()).isEqualTo(OutboxEventType.LINK_UPDATE);
        assertThat(saved.getMessageKey()).isEqualTo("1");
        assertThat(saved.getPayload()).isEqualTo("{}");
        assertThat(saved.getStatus()).isEqualTo(OutboxMessageStatus.PENDING);
        assertThat(status(saved.getId())).isEqualTo("PENDING");
    }

    @Test
    void claimBatch_whenMessagesAreReady_thenMarksThemProcessingAndReturnsBatch() {
        OutboxMessage first = outboxMessageRepository.save(message("1", NOW.minusSeconds(3)));
        OutboxMessage second = outboxMessageRepository.save(message("2", NOW.minusSeconds(2)));
        outboxMessageRepository.save(message("3", NOW.minusSeconds(1)));

        List<OutboxMessage> claimed = outboxMessageRepository.claimBatch(NOW, LOCKED_UNTIL, 2);

        assertThat(claimed).extracting(OutboxMessage::getId).containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(claimed).extracting(OutboxMessage::getStatus).containsOnly(OutboxMessageStatus.PROCESSING);
        assertThat(claimed).extracting(OutboxMessage::getLockedUntil).containsOnly(LOCKED_UNTIL);
        assertThat(status(first.getId())).isEqualTo("PROCESSING");
        assertThat(status(second.getId())).isEqualTo("PROCESSING");
    }

    @Test
    void claimBatch_whenProcessingMessageLockIsActive_thenDoesNotClaimItAgain() {
        OutboxMessage lockedMessage = outboxMessageRepository.save(new OutboxMessage(
                UUID.randomUUID(),
                OutboxEventType.LINK_UPDATE,
                "1",
                "{}",
                OutboxMessageStatus.PROCESSING,
                0,
                NOW.minusSeconds(1),
                LOCKED_UNTIL,
                NOW.minusSeconds(1),
                NOW.minusSeconds(1),
                null,
                null));

        List<OutboxMessage> claimed = outboxMessageRepository.claimBatch(NOW, NOW.plusSeconds(30), 10);

        assertThat(claimed).extracting(OutboxMessage::getId).doesNotContain(lockedMessage.getId());
    }

    @Test
    void claimBatch_whenProcessingMessageLockExpired_thenClaimsItAgain() {
        OutboxMessage expiredMessage = outboxMessageRepository.save(new OutboxMessage(
                UUID.randomUUID(),
                OutboxEventType.LINK_UPDATE,
                "1",
                "{}",
                OutboxMessageStatus.PROCESSING,
                0,
                NOW.minusSeconds(1),
                NOW.minusSeconds(1),
                NOW.minusSeconds(1),
                NOW.minusSeconds(1),
                null,
                null));

        List<OutboxMessage> claimed = outboxMessageRepository.claimBatch(NOW, LOCKED_UNTIL, 10);

        assertThat(claimed).extracting(OutboxMessage::getId).containsExactly(expiredMessage.getId());
        assertThat(claimed.getFirst().getLockedUntil()).isEqualTo(LOCKED_UNTIL);
    }

    @Test
    void markSent_whenMessageExists_thenMarksMessageSent() {
        OutboxMessage message = outboxMessageRepository.save(message("1", NOW.minusSeconds(1)));
        outboxMessageRepository.claimBatch(NOW, LOCKED_UNTIL, 10);

        outboxMessageRepository.markSent(message.getId(), NOW.plusSeconds(5));

        assertThat(status(message.getId())).isEqualTo("SENT");
        assertThat(sentAt(message.getId())).isEqualTo(NOW.plusSeconds(5));
        assertThat(lockedUntil(message.getId())).isNull();
        assertThat(lastError(message.getId())).isNull();
    }

    @Test
    void markFailed_whenAttemptsRemain_thenReturnsMessageToPending() {
        OutboxMessage message = outboxMessageRepository.save(message("1", NOW.minusSeconds(1)));

        outboxMessageRepository.markFailed(message.getId(), 3, NOW.plusSeconds(10), "boom", NOW.plusSeconds(1));

        assertThat(status(message.getId())).isEqualTo("PENDING");
        assertThat(attempts(message.getId())).isEqualTo(1);
        assertThat(nextAttemptAt(message.getId())).isEqualTo(NOW.plusSeconds(10));
        assertThat(lastError(message.getId())).isEqualTo("boom");
        assertThat(lockedUntil(message.getId())).isNull();
    }

    @Test
    void markFailed_whenMaxAttemptsReached_thenMarksMessageFailed() {
        OutboxMessage message = outboxMessageRepository.save(new OutboxMessage(
                UUID.randomUUID(),
                OutboxEventType.LINK_UPDATE,
                "1",
                "{}",
                OutboxMessageStatus.PROCESSING,
                2,
                NOW.minusSeconds(1),
                LOCKED_UNTIL,
                NOW.minusSeconds(1),
                NOW.minusSeconds(1),
                null,
                null));

        outboxMessageRepository.markFailed(message.getId(), 3, NOW.plusSeconds(10), "boom", NOW.plusSeconds(1));

        assertThat(status(message.getId())).isEqualTo("FAILED");
        assertThat(attempts(message.getId())).isEqualTo(3);
        assertThat(lastError(message.getId())).isEqualTo("boom");
        assertThat(lockedUntil(message.getId())).isNull();
    }

    @Test
    void claimBatch_whenTwoClaimsRunConcurrently_thenTheyDoNotReturnSameMessages() throws Exception {
        for (int index = 1; index <= 4; index++) {
            outboxMessageRepository.save(message(Integer.toString(index), NOW.minusSeconds(1)));
        }

        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch startLatch = new CountDownLatch(2);
        try {
            var firstFuture = executor.submit(() -> claimTwo(startLatch));
            var secondFuture = executor.submit(() -> claimTwo(startLatch));

            List<UUID> firstClaim = firstFuture.get(5, TimeUnit.SECONDS);
            List<UUID> secondClaim = secondFuture.get(5, TimeUnit.SECONDS);

            assertThat(firstClaim).hasSize(2);
            assertThat(secondClaim).hasSize(2);
            assertThat(firstClaim).doesNotContainAnyElementsOf(secondClaim);

            var allClaimed = new HashSet<UUID>();
            allClaimed.addAll(firstClaim);
            allClaimed.addAll(secondClaim);
            assertThat(allClaimed).hasSize(4);
        } finally {
            executor.shutdownNow();
        }
    }

    private List<UUID> claimTwo(CountDownLatch startLatch) throws InterruptedException {
        startLatch.countDown();
        assertThat(startLatch.await(5, TimeUnit.SECONDS)).isTrue();
        return outboxMessageRepository.claimBatch(NOW, LOCKED_UNTIL, 2).stream()
                .map(OutboxMessage::getId)
                .toList();
    }

    private OutboxMessage message(String key, Instant nextAttemptAt) {
        return new OutboxMessage(
                UUID.randomUUID(),
                OutboxEventType.LINK_UPDATE,
                key,
                "{}",
                OutboxMessageStatus.PENDING,
                0,
                nextAttemptAt,
                null,
                nextAttemptAt,
                nextAttemptAt,
                null,
                null);
    }

    private String status(UUID id) {
        return jdbcTemplate.queryForObject("select status from outbox_message where id = ?", String.class, id);
    }

    private int attempts(UUID id) {
        return jdbcTemplate.queryForObject("select attempts from outbox_message where id = ?", Integer.class, id);
    }

    private Instant nextAttemptAt(UUID id) {
        return timestamp("select next_attempt_at from outbox_message where id = ?", id);
    }

    private Instant lockedUntil(UUID id) {
        return timestamp("select locked_until from outbox_message where id = ?", id);
    }

    private Instant sentAt(UUID id) {
        return timestamp("select sent_at from outbox_message where id = ?", id);
    }

    private String lastError(UUID id) {
        return jdbcTemplate.queryForObject("select last_error from outbox_message where id = ?", String.class, id);
    }

    private Instant timestamp(String sql, UUID id) {
        OffsetDateTime value = jdbcTemplate.queryForObject(sql, OffsetDateTime.class, id);
        return value == null ? null : value.toInstant();
    }
}
