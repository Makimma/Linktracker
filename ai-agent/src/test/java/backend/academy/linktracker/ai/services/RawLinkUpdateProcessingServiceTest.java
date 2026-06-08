package backend.academy.linktracker.ai.services;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.kafka.producer.ProcessedLinkUpdateKafkaProducer;
import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RawLinkUpdateProcessingServiceTest {

    private final AiUpdateProcessor aiUpdateProcessor = mock(AiUpdateProcessor.class);
    private final ProcessedLinkUpdateKafkaProducer producer = mock(ProcessedLinkUpdateKafkaProducer.class);
    private final RawLinkUpdateProcessingService processingService =
            new RawLinkUpdateProcessingService(aiUpdateProcessor, producer);

    @Test
    void process_whenUpdateIsProcessed_thenPublishesResult() {
        RawLinkUpdateEvent rawEvent = mock(RawLinkUpdateEvent.class);
        ProcessedLinkUpdateEvent processedEvent = mock(ProcessedLinkUpdateEvent.class);
        when(aiUpdateProcessor.process(rawEvent)).thenReturn(Optional.of(processedEvent));

        processingService.process(rawEvent);

        verify(producer).publish(processedEvent);
    }

    @Test
    void process_whenUpdateIsFiltered_thenDoesNotPublish() {
        RawLinkUpdateEvent rawEvent = mock(RawLinkUpdateEvent.class);
        when(aiUpdateProcessor.process(rawEvent)).thenReturn(Optional.empty());

        processingService.process(rawEvent);

        verifyNoInteractions(producer);
    }
}
