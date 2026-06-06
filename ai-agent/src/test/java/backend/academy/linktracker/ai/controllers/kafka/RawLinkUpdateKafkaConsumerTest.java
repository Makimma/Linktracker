package backend.academy.linktracker.ai.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.properties.KafkaProperties;
import backend.academy.linktracker.ai.services.AiUpdateProcessor;
import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class RawLinkUpdateKafkaConsumerTest {

    private final AiUpdateProcessor processor = mock(AiUpdateProcessor.class);
    private final KafkaTemplate<String, Object> kafkaTemplate = mock();
    private final KafkaProperties kafkaProperties = kafkaProperties();
    private final RawLinkUpdateKafkaConsumer consumer =
            new RawLinkUpdateKafkaConsumer(processor, kafkaTemplate, kafkaProperties);

    @Test
    void consume_whenPublishingFails_thenPropagatesFailure() {
        RawLinkUpdateEvent rawEvent = mock(RawLinkUpdateEvent.class);
        ProcessedLinkUpdateEvent processedEvent = processedEvent();
        when(processor.process(rawEvent)).thenReturn(Optional.of(processedEvent));
        when(kafkaTemplate.send("processed-topic", "1", processedEvent))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")));

        assertThatThrownBy(() -> consumer.consume(rawEvent))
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
