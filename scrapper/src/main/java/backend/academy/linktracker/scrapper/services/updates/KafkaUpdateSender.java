package backend.academy.linktracker.scrapper.services.updates;

import static backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper.isValid;

import backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import com.example.notification.LinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.notifications", name = "transport", havingValue = "kafka", matchIfMissing = true)
public class KafkaUpdateSender implements UpdateSender {

    private final KafkaTemplate<String, LinkUpdateEvent> kafkaTemplate;
    private final KafkaProperties kafkaProperties;

    @Override
    public boolean send(UpdateNotification notification) {
        if (notification == null || notification.chatIds() == null) {
            return false;
        }

        if (notification.chatIds().isEmpty()) {
            return true;
        }

        LinkUpdate update = LinkUpdateMapper.toLinkUpdate(notification);

        if (!isValid(update)) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .log("Skip bot notification: invalid update payload");
            return false;
        }

        try {
            kafkaTemplate
                    .send(
                            kafkaProperties.getUpdateTopic(),
                            update.id().toString(),
                            new LinkUpdateEvent(
                                    update.eventId().toString(),
                                    update.id(),
                                    update.url(),
                                    update.description(),
                                    update.tgChatIds()))
                    .get();
            return true;
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("topic", kafkaProperties.getUpdateTopic())
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Kafka notification failed");
            return false;
        }
    }
}
