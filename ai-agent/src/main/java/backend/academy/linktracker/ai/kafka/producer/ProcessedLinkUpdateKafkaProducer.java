package backend.academy.linktracker.ai.kafka.producer;

import backend.academy.linktracker.ai.properties.KafkaProperties;
import com.example.notification.ProcessedLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessedLinkUpdateKafkaProducer {

    private final KafkaProperties kafkaProperties;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(ProcessedLinkUpdateEvent event) {
        kafkaTemplate
                .send(kafkaProperties.getProcessedTopic(), Long.toString(event.getId()), event)
                .join();
        log.atInfo()
                .addKeyValue("eventId", event.getEventId())
                .addKeyValue("linkId", event.getId())
                .addKeyValue("topic", kafkaProperties.getProcessedTopic())
                .log("Published processed link update");
    }
}
