package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.OutboxProperties;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class OutboxPublisherTest {

    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    private static final Duration LOCK_TTL = Duration.ofMinutes(1);
    private static final Duration RETRY_DELAY = Duration.ofSeconds(10);

    private final OutboxMessageRepository outboxMessageRepository = Mockito.mock(OutboxMessageRepository.class);
    private final UpdateSender updateSender = Mockito.mock(UpdateSender.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OutboxProperties outboxProperties = outboxProperties();
    private final OutboxPublisher publisher = new OutboxPublisher(
            outboxMessageRepository,
            updateSender,
            outboxProperties,
            objectMapper,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void publishPending_whenSenderSucceeds_thenMarksMessageSent() throws Exception {
        UpdateNotification notification = notification();
        OutboxMessage message = message(objectMapper.writeValueAsString(notification));
        when(outboxMessageRepository.claimBatch(NOW, NOW.plus(LOCK_TTL), 10)).thenReturn(List.of(message));
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(true);

        publisher.publishPending();

        ArgumentCaptor<UpdateNotification> notificationCaptor = ArgumentCaptor.forClass(UpdateNotification.class);
        verify(updateSender).send(notificationCaptor.capture());
        assertThat(notificationCaptor.getValue()).usingRecursiveComparison().isEqualTo(notification);
        verify(outboxMessageRepository).markSent(message.getId(), NOW);
        verify(outboxMessageRepository, never()).markFailed(any(), anyInt(), any(), any(), any());
    }

    @Test
    void publishPending_whenSenderReturnsFalse_thenMarksMessageFailed() throws Exception {
        OutboxMessage message = message(objectMapper.writeValueAsString(notification()));
        when(outboxMessageRepository.claimBatch(NOW, NOW.plus(LOCK_TTL), 10)).thenReturn(List.of(message));
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(false);

        publisher.publishPending();

        verify(outboxMessageRepository)
                .markFailed(message.getId(), 3, NOW.plus(RETRY_DELAY), "Update sender returned false", NOW);
        verify(outboxMessageRepository, never()).markSent(any(), any());
    }

    @Test
    void publishPending_whenPayloadCannotBeDeserialized_thenMarksMessageFailed() {
        OutboxMessage message = message("{");
        when(outboxMessageRepository.claimBatch(NOW, NOW.plus(LOCK_TTL), 10)).thenReturn(List.of(message));

        publisher.publishPending();

        verify(updateSender, never()).send(any());
        verify(outboxMessageRepository)
                .markFailed(eq(message.getId()), eq(3), eq(NOW.plus(RETRY_DELAY)), any(String.class), eq(NOW));
    }

    @Test
    void publishPending_whenClaimFails_thenDoesNotSendUpdates() {
        when(outboxMessageRepository.claimBatch(NOW, NOW.plus(LOCK_TTL), 10))
                .thenThrow(new IllegalStateException("database is unavailable"));

        publisher.publishPending();

        verify(updateSender, never()).send(any());
        verify(outboxMessageRepository, never()).markSent(any(), any());
        verify(outboxMessageRepository, never()).markFailed(any(), anyInt(), any(), any(), any());
    }

    private OutboxMessage message(String payload) {
        return OutboxMessage.linkUpdate(UUID.randomUUID(), "10", payload, NOW.minusSeconds(1));
    }

    private UpdateNotification notification() {
        return new UpdateNotification(10L, "https://example.com", "updated", List.of(1L, 2L));
    }

    private OutboxProperties outboxProperties() {
        OutboxProperties properties = new OutboxProperties();
        properties.setBatchSize(10);
        properties.setLockTtl(LOCK_TTL);
        properties.setRetryDelay(RETRY_DELAY);
        properties.setMaxAttempts(3);
        return properties;
    }
}
