package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaNotificationTransport extends ValidatingNotificationTransport {

    private final KafkaTemplate<String, RawLinkUpdateEvent> kafkaTemplate;
    private final KafkaProperties kafkaProperties;

    @Override
    protected NotificationDeliveryResult sendValid(LinkUpdate update) {
        try {
            kafkaTemplate
                    .send(
                            kafkaProperties.getUpdateTopic(),
                            update.id().toString(),
                            new RawLinkUpdateEvent(
                                    update.eventId().toString(),
                                    update.id(),
                                    update.url(),
                                    update.description(),
                                    update.author(),
                                    update.tgChatIds()))
                    .get();
            return NotificationDeliveryResult.SENT;
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("topic", kafkaProperties.getUpdateTopic())
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Kafka notification failed");
            return NotificationDeliveryResult.FAILED;
        }
    }
}
