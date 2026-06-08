package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.kafka.producer.ProcessedLinkUpdateKafkaProducer;
import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RawLinkUpdateProcessingService {

    private final AiUpdateProcessor aiUpdateProcessor;
    private final ProcessedLinkUpdateKafkaProducer producer;

    public void process(RawLinkUpdateEvent event) {
        aiUpdateProcessor.process(event).ifPresentOrElse(producer::publish, () -> log.atInfo()
                .addKeyValue("eventId", event != null ? event.getEventId() : null)
                .log("Raw link update filtered out"));
    }
}
