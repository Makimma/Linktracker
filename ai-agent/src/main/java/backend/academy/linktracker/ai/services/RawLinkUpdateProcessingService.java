package backend.academy.linktracker.ai.services;

import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RawLinkUpdateProcessingService {

    private final AiUpdateProcessor aiUpdateProcessor;
    private final UpdateGroupingService groupingService;

    public void process(RawLinkUpdateEvent event) {
        aiUpdateProcessor.process(event).ifPresentOrElse(groupingService::add, () -> log.atInfo()
                .addKeyValue("eventId", event != null ? event.getEventId() : null)
                .log("Raw link update filtered out"));
    }
}
