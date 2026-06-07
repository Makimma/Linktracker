package backend.academy.linktracker.ai.kafka.consumer;

import backend.academy.linktracker.ai.services.RawLinkUpdateProcessingService;
import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RawLinkUpdateKafkaConsumer {

    private final RawLinkUpdateProcessingService processingService;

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
        processingService.process(event);
    }
}
