package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LinkUpdateOutboxService {

    private final LinkRepository linkRepository;
    private final OutboxMessageRepository outboxMessageRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public boolean saveLinkUpdateAndOutboxMessage(Link link, Instant newUpdatedAt, UpdateNotification notification) {
        link.setLastUpdatedAt(newUpdatedAt);
        linkRepository.save(link);

        Instant now = clock.instant();
        UpdateNotification notificationWithEventId = ensureEventId(notification);
        outboxMessageRepository.save(OutboxMessage.linkUpdate(
                notificationWithEventId.eventId(),
                notificationWithEventId.linkId().toString(),
                serialize(notificationWithEventId),
                now));
        return true;
    }

    private UpdateNotification ensureEventId(UpdateNotification notification) {
        if (notification.eventId() != null) {
            return notification;
        }

        return new UpdateNotification(
                UUID.randomUUID(),
                notification.linkId(),
                notification.url(),
                notification.description(),
                notification.chatIds());
    }

    private String serialize(UpdateNotification notification) {
        try {
            return objectMapper.writeValueAsString(notification);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize link update outbox payload", exception);
        }
    }
}
