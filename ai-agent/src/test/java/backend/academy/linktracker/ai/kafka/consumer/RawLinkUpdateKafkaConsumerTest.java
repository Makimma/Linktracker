package backend.academy.linktracker.ai.kafka.consumer;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.ai.services.RawLinkUpdateProcessingService;
import com.example.notification.RawLinkUpdateEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class RawLinkUpdateKafkaConsumerTest {

    private final RawLinkUpdateProcessingService processingService = mock();
    private final RawLinkUpdateKafkaConsumer consumer = new RawLinkUpdateKafkaConsumer(processingService);

    @Test
    void consume_whenEventReceived_thenDelegatesProcessingToService() {
        RawLinkUpdateEvent event = new RawLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                1L,
                "https://github.com/user/repo",
                "Description",
                "octocat",
                List.of(10L));

        consumer.consume(event);

        verify(processingService).process(event);
    }
}
