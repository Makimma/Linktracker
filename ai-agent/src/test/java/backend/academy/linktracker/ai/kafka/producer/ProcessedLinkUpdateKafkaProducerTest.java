package backend.academy.linktracker.ai.kafka.producer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.properties.KafkaProperties;
import com.example.notification.ProcessedLinkUpdateEvent;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class ProcessedLinkUpdateKafkaProducerTest {

    private final KafkaTemplate<String, Object> kafkaTemplate = mock();
    private final KafkaProperties kafkaProperties = kafkaProperties();
    private final ProcessedLinkUpdateKafkaProducer producer =
            new ProcessedLinkUpdateKafkaProducer(kafkaProperties, kafkaTemplate);

    @Test
    void publish_whenKafkaSendSucceeds_thenSendsEventToProcessedTopic() {
        ProcessedLinkUpdateEvent processedEvent = processedEvent();
        when(kafkaTemplate.send("processed-topic", "1", processedEvent))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.publish(processedEvent);

        verify(kafkaTemplate).send("processed-topic", "1", processedEvent);
    }

    @Test
    void publish_whenKafkaSendFails_thenPropagatesFailure() {
        ProcessedLinkUpdateEvent processedEvent = processedEvent();
        when(kafkaTemplate.send("processed-topic", "1", processedEvent))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")));

        assertThatThrownBy(() -> producer.publish(processedEvent))
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    private static KafkaProperties kafkaProperties() {
        KafkaProperties properties = new KafkaProperties();
        properties.setProcessedTopic("processed-topic");
        return properties;
    }

    private static ProcessedLinkUpdateEvent processedEvent() {
        return new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                1L,
                "https://github.com/user/repo",
                "AI summary",
                "octocat",
                List.of(10L),
                "HIGH");
    }
}
