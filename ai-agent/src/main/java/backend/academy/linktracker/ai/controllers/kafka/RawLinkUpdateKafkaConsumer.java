package backend.academy.linktracker.ai.controllers.kafka;

import backend.academy.linktracker.ai.properties.KafkaProperties;
import backend.academy.linktracker.ai.services.AiUpdateProcessor;
import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RawLinkUpdateKafkaConsumer {

    private final AiUpdateProcessor aiUpdateProcessor;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaProperties kafkaProperties;

    @RetryableTopic(
            attempts = "#{@kafkaProperties.maxAttempts}",
            backOff = @BackOff(delayString = "#{@kafkaProperties.retryBackoffMs}"),
            autoCreateTopics = "#{@kafkaProperties.retryTopic.autoCreate}",
            numPartitions = "#{@kafkaProperties.retryTopic.partitions}",
            replicationFactor = "#{@kafkaProperties.retryTopic.replicationFactor}",
            retryTopicSuffix = "-retry",
            dltTopicSuffix = "-dlt",
            autoStartDltHandler = "false")
    @KafkaListener(topics = "#{@kafkaProperties.rawTopic}")
    public void consume(RawLinkUpdateEvent event) {
        aiUpdateProcessor.process(event).ifPresentOrElse(this::publish, () -> log.atInfo()
                .addKeyValue("eventId", event != null ? event.getEventId() : null)
                .log("Raw link update filtered out"));
    }

    private void publish(ProcessedLinkUpdateEvent event) {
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
