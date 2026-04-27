package backend.academy.linktracker.scrapper.services.updates;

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
public class KafkaUpdateSender extends ValidatingUpdateSender {

    private final KafkaTemplate<String, LinkUpdateEvent> kafkaTemplate;
    private final KafkaProperties kafkaProperties;

    @Override
    protected boolean sendValid(LinkUpdate update) {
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
