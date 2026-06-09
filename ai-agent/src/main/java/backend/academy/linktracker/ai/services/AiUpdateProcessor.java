package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.prioritization.UpdatePriority;
import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiUpdateProcessor {

    private final UpdateFilter updateFilter;
    private final UpdateSummarizer updateSummarizer;
    private final UpdatePrioritizer updatePrioritizer;

    public Optional<ProcessedLinkUpdateEvent> process(RawLinkUpdateEvent event) {
        if (!updateFilter.shouldProcess(event)) {
            return Optional.empty();
        }

        String description = updateSummarizer.summarize(event.getDescription());
        UpdatePriority priority = updatePrioritizer.prioritize(event.getDescription());

        return Optional.of(new ProcessedLinkUpdateEvent(
                event.getEventId(),
                event.getId(),
                event.getUrl(),
                description,
                event.getAuthor(),
                event.getTgChatIds(),
                priority.name()));
    }
}
