package backend.academy.linktracker.ai.grouping;

import com.example.notification.ProcessedLinkUpdateEvent;
import java.util.ArrayList;
import java.util.List;

public final class PendingGroup {

    private final List<ProcessedLinkUpdateEvent> events = new ArrayList<>();

    public synchronized void add(ProcessedLinkUpdateEvent event) {
        events.add(event);
    }

    public synchronized List<ProcessedLinkUpdateEvent> snapshot() {
        return List.copyOf(events);
    }
}
