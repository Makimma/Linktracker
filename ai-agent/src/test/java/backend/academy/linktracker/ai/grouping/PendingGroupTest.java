package backend.academy.linktracker.ai.grouping;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.notification.ProcessedLinkUpdateEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class PendingGroupTest {

    @Test
    void snapshot_whenEventsWereAdded_thenReturnsImmutableCopyInInsertionOrder() {
        PendingGroup group = new PendingGroup();
        ProcessedLinkUpdateEvent first = event(1L);
        ProcessedLinkUpdateEvent second = event(2L);

        group.add(first);
        group.add(second);

        List<ProcessedLinkUpdateEvent> snapshot = group.snapshot();

        assertThat(snapshot).containsExactly(first, second);
        assertThat(snapshot).isUnmodifiable();
    }

    private static ProcessedLinkUpdateEvent event(long id) {
        return new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                id,
                "https://github.com/user/repo",
                "Description",
                "octocat",
                List.of(10L),
                "MEDIUM");
    }
}
