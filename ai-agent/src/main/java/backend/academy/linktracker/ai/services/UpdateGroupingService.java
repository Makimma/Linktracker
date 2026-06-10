package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.grouping.PendingGroup;
import backend.academy.linktracker.ai.kafka.producer.ProcessedLinkUpdateKafkaProducer;
import backend.academy.linktracker.ai.prioritization.UpdatePriority;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.ProcessedLinkUpdateEvent;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateGroupingService {

    private final TaskScheduler taskScheduler;
    private final AiAgentProperties properties;
    private final ProcessedLinkUpdateKafkaProducer producer;
    private final ConcurrentMap<Long, PendingGroup> groups = new ConcurrentHashMap<>();

    public void add(ProcessedLinkUpdateEvent event) {
        event.getTgChatIds().forEach(tgChatId -> {
            ProcessedLinkUpdateEvent eventForChat = copyForChat(event, tgChatId);
            AtomicReference<PendingGroup> createdGroup = new AtomicReference<>();

            groups.compute(tgChatId, (ignored, pendingGroup) -> {
                PendingGroup group = pendingGroup;
                if (group == null) {
                    group = new PendingGroup();
                    createdGroup.set(group);
                }
                group.add(eventForChat);
                return group;
            });

            PendingGroup group = createdGroup.get();
            if (group != null) {
                scheduleFlush(tgChatId, group);
            }
        });
    }

    private void scheduleFlush(Long tgChatId, PendingGroup group) {
        Instant executionTime =
                Instant.now().plusMillis(properties.getGrouping().getWindowMs());
        taskScheduler.schedule(() -> flush(tgChatId, group), executionTime);
    }

    private void flush(Long tgChatId, PendingGroup expectedGroup) {
        if (!groups.remove(tgChatId, expectedGroup)) {
            return;
        }

        ProcessedLinkUpdateEvent result = merge(tgChatId, expectedGroup.snapshot());
        producer.publish(result);
    }

    private ProcessedLinkUpdateEvent merge(Long tgChatId, List<ProcessedLinkUpdateEvent> events) {
        if (events.size() == 1) {
            return events.getFirst();
        }

        ProcessedLinkUpdateEvent first = events.getFirst();
        String description = IntStream.range(0, events.size())
                .mapToObj(index -> {
                    ProcessedLinkUpdateEvent event = events.get(index);
                    return "%d. %s - %s".formatted(index + 1, event.getUrl(), event.getDescription());
                })
                .collect(Collectors.joining("\n"));
        String priority = events.stream()
                .map(ProcessedLinkUpdateEvent::getPriority)
                .map(UpdatePriority::from)
                .max(Comparator.comparingInt(UpdatePriority::rank))
                .orElseThrow()
                .name();

        return new ProcessedLinkUpdateEvent(
                first.getEventId(),
                first.getId(),
                first.getUrl(),
                description,
                first.getAuthor(),
                List.of(tgChatId),
                priority);
    }

    private ProcessedLinkUpdateEvent copyForChat(ProcessedLinkUpdateEvent event, Long tgChatId) {
        return new ProcessedLinkUpdateEvent(
                event.getEventId(),
                event.getId(),
                event.getUrl(),
                event.getDescription(),
                event.getAuthor(),
                List.of(tgChatId),
                event.getPriority());
    }
}
