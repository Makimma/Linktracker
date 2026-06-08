package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.OutboxEventType;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.entities.OutboxMessageStatus;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class LinkUpdateOutboxServiceTest {

    private static final Instant OLD_UPDATED_AT = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant NEW_UPDATED_AT = Instant.parse("2026-03-10T12:00:00Z");
    private static final Instant NOW = Instant.parse("2026-03-10T12:01:00Z");

    private final LinkRepository linkRepository = Mockito.mock(LinkRepository.class);
    private final OutboxMessageRepository outboxMessageRepository = Mockito.mock(OutboxMessageRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final LinkUpdateOutboxService service = new LinkUpdateOutboxService(
            linkRepository, outboxMessageRepository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void saveLinkUpdateAndOutboxMessage_whenCalled_thenSavesLinkAndOutboxMessage() throws Exception {
        Link link = new Link(10L, "https://example.com", OLD_UPDATED_AT);
        UpdateNotification notification =
                new UpdateNotification(UUID.randomUUID(), 10L, "https://example.com", "updated", null, List.of(1L, 2L));
        when(outboxMessageRepository.save(any(OutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        boolean result = service.saveLinkUpdateAndOutboxMessage(link, NEW_UPDATED_AT, notification);

        assertThat(result).isTrue();
        assertThat(link.getLastUpdatedAt()).isEqualTo(NEW_UPDATED_AT);
        verify(linkRepository).save(same(link));

        ArgumentCaptor<OutboxMessage> messageCaptor = ArgumentCaptor.forClass(OutboxMessage.class);
        verify(outboxMessageRepository).save(messageCaptor.capture());

        OutboxMessage message = messageCaptor.getValue();
        assertThat(message.getId()).isEqualTo(notification.eventId());
        assertThat(message.getEventType()).isEqualTo(OutboxEventType.LINK_UPDATE);
        assertThat(message.getMessageKey()).isEqualTo("10");
        assertThat(message.getStatus()).isEqualTo(OutboxMessageStatus.PENDING);
        assertThat(message.getAttempts()).isZero();
        assertThat(message.getNextAttemptAt()).isEqualTo(NOW);
        assertThat(message.getCreatedAt()).isEqualTo(NOW);
        assertThat(message.getUpdatedAt()).isEqualTo(NOW);
        assertThat(message.getLockedUntil()).isNull();
        assertThat(message.getSentAt()).isNull();
        assertThat(message.getLastError()).isNull();

        assertThat(objectMapper.readValue(message.getPayload(), UpdateNotification.class))
                .usingRecursiveComparison()
                .isEqualTo(notification);
    }
}
