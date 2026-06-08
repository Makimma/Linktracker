package backend.academy.linktracker.bot.controllers.kafka;

import backend.academy.linktracker.bot.requests.LinkUpdate;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.example.notification.ProcessedLinkUpdateEvent;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateKafkaConsumer {

    private final Validator validator;
    private final BotUpdatesService botUpdatesService;

    @RetryableTopic(
            attempts = "#{@kafkaProperties.maxAttempts}",
            backOff = @BackOff(delayString = "#{@kafkaProperties.retryBackoffMs}"),
            autoCreateTopics = "#{@kafkaProperties.retryTopic.autoCreate}",
            numPartitions = "#{@kafkaProperties.retryTopic.partitions}",
            replicationFactor = "#{@kafkaProperties.retryTopic.replicationFactor}",
            retryTopicSuffix = "-retry",
            dltTopicSuffix = "-dlt",
            autoStartDltHandler = "false",
            exclude = {ConstraintViolationException.class, IllegalArgumentException.class})
    @KafkaListener(topics = "#{@kafkaProperties.updateTopic}")
    public void consume(ProcessedLinkUpdateEvent event) {
        LinkUpdate update = new LinkUpdate(
                parseEventId(event.getEventId()),
                event.getId(),
                event.getUrl(),
                event.getDescription(),
                event.getAuthor(),
                event.getTgChatIds());

        var violations = validator.validate(update);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        log.atInfo()
                .addKeyValue("eventId", update.eventId())
                .addKeyValue("updateId", update.id())
                .addKeyValue("url", update.url())
                .addKeyValue("tgChatIdsCount", update.tgChatIds().size())
                .log("Received Kafka bot update notification");

        botUpdatesService.sendMessages(
                update.eventId(), update.id(), update.url(), update.description(), update.tgChatIds());
    }

    private static UUID parseEventId(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("event id is required");
        }

        return UUID.fromString(eventId);
    }
}
