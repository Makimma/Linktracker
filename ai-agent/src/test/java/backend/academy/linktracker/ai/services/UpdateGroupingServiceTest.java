package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.ai.kafka.producer.ProcessedLinkUpdateKafkaProducer;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.ProcessedLinkUpdateEvent;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.TaskScheduler;

class UpdateGroupingServiceTest {

    private final TaskScheduler taskScheduler = mock(TaskScheduler.class);
    private final ProcessedLinkUpdateKafkaProducer producer = mock(ProcessedLinkUpdateKafkaProducer.class);
    private final UpdateGroupingService groupingService =
            new UpdateGroupingService(taskScheduler, properties(), producer);

    @Test
    void add_whenEventHasMultipleChatIds_thenSchedulesEachChatGroup() {
        groupingService.add(event(1L, "Description", "MEDIUM", List.of(10L, 20L)));

        verify(taskScheduler, times(2)).schedule(any(Runnable.class), any(Instant.class));
    }

    @Test
    void add_whenSingleEventWindowExpires_thenPublishesEventWithoutChangingDescription() {
        groupingService.add(event(1L, "Description", "LOW", List.of(10L)));
        ArgumentCaptor<Runnable> taskCaptor = scheduledTaskCaptor();
        taskCaptor.getValue().run();

        ArgumentCaptor<ProcessedLinkUpdateEvent> eventCaptor =
                ArgumentCaptor.forClass(ProcessedLinkUpdateEvent.class);
        verify(producer).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getDescription()).isEqualTo("Description");
        assertThat(eventCaptor.getValue().getPriority()).isEqualTo("LOW");
        assertThat(eventCaptor.getValue().getTgChatIds()).containsExactly(10L);
    }

    @Test
    void add_whenMultipleEventsArriveForSameChat_thenPublishesNumberedListWithHighestPriority() {
        groupingService.add(event(1L, "First update", "LOW", List.of(10L)));
        groupingService.add(event(2L, "Second update", "HIGH", List.of(10L)));
        ArgumentCaptor<Runnable> taskCaptor = scheduledTaskCaptor();
        taskCaptor.getValue().run();

        ArgumentCaptor<ProcessedLinkUpdateEvent> eventCaptor =
                ArgumentCaptor.forClass(ProcessedLinkUpdateEvent.class);
        verify(producer).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getDescription())
                .isEqualTo(
                        "1. https://github.com/user/repo/1 - First update\n"
                                + "2. https://github.com/user/repo/2 - Second update");
        assertThat(eventCaptor.getValue().getPriority()).isEqualTo("HIGH");
        assertThat(eventCaptor.getValue().getTgChatIds()).containsExactly(10L);
    }

    @Test
    void flush_whenSameTaskRunsTwice_thenPublishesOnlyOnce() {
        groupingService.add(event(1L, "Description", "MEDIUM", List.of(10L)));
        ArgumentCaptor<Runnable> taskCaptor = scheduledTaskCaptor();
        taskCaptor.getValue().run();
        taskCaptor.getValue().run();

        verify(producer).publish(any(ProcessedLinkUpdateEvent.class));
    }

    private ArgumentCaptor<Runnable> scheduledTaskCaptor() {
        ArgumentCaptor<Runnable> taskCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(taskScheduler).schedule(taskCaptor.capture(), any(Instant.class));
        return taskCaptor;
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getGrouping().setWindowMs(1000);
        return properties;
    }

    private static ProcessedLinkUpdateEvent event(
            long id, String description, String priority, List<Long> tgChatIds) {
        return new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                id,
                "https://github.com/user/repo/" + id,
                description,
                "octocat",
                tgChatIds,
                priority);
    }
}
