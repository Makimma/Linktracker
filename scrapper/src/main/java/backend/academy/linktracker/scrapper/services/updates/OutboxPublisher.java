package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.entities.OutboxEventType;
import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.OutboxProperties;
import backend.academy.linktracker.scrapper.repository.OutboxMessageRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {

    private final OutboxMessageRepository outboxMessageRepository;
    private final UpdateSender updateSender;
    private final OutboxProperties outboxProperties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Scheduled(fixedDelayString = "#{@outboxProperties.pollInterval.toMillis()}")
    public void publishPending() {
        Instant now = clock.instant();
        List<OutboxMessage> messages;

        try {
            messages = outboxMessageRepository.claimBatch(
                    now, now.plus(outboxProperties.getLockTtl()), outboxProperties.getBatchSize());
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Failed to claim outbox messages");
            return;
        }

        for (OutboxMessage message : messages) {
            publish(message);
        }
    }

    private void publish(OutboxMessage message) {
        try {
            if (message.getEventType() != OutboxEventType.LINK_UPDATE) {
                markFailed(message, "Unsupported outbox event type: " + message.getEventType());
                return;
            }

            UpdateNotification notification = deserializeNotification(message);

            if (updateSender.send(notification)) {
                outboxMessageRepository.markSent(message.getId(), clock.instant());
                return;
            }

            markFailed(message, "Update sender returned false");
        } catch (Exception ex) {
            markFailed(message, ex);
        }
    }

    private UpdateNotification deserializeNotification(OutboxMessage message) throws JsonProcessingException {
        return objectMapper.readValue(message.getPayload(), UpdateNotification.class);
    }

    private void markFailed(OutboxMessage message, Exception exception) {
        log.atWarn()
                .addKeyValue("outboxMessageId", message.getId())
                .addKeyValue("eventType", message.getEventType())
                .addKeyValue("errorMessage", exception.getMessage())
                .setCause(exception)
                .log("Outbox message publishing failed");

        markFailed(message, exception.getMessage());
    }

    private void markFailed(OutboxMessage message, String error) {
        Instant now = clock.instant();
        outboxMessageRepository.markFailed(
                message.getId(),
                outboxProperties.getMaxAttempts(),
                now.plus(outboxProperties.getRetryDelay()),
                error,
                now);
    }
}
