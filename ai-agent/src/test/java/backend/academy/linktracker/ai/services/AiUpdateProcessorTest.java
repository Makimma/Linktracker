package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.clients.SummarizationClient;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.RawLinkUpdateEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiUpdateProcessorTest {

    private final AiAgentProperties properties = properties();
    private final SummarizationClient summarizationClient = mock(SummarizationClient.class);
    private final AiUpdateProcessor processor = new AiUpdateProcessor(
            new UpdateFilter(properties),
            new UpdateSummarizer(properties, summarizationClient),
            new UpdatePrioritizer(properties));

    @Test
    void process_whenEventPassesFiltering_thenReturnsProcessedEvent() {
        when(summarizationClient.summarize("Long enough description")).thenReturn("AI summary");

        var result = processor.process(event("Long enough description", "octocat"));

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().getEventId()).hasToString("11111111-1111-1111-1111-111111111111");
        assertThat(result.orElseThrow().getId()).isEqualTo(1L);
        assertThat(result.orElseThrow().getDescription()).hasToString("AI summary");
        assertThat(result.orElseThrow().getAuthor()).hasToString("octocat");
        assertThat(result.orElseThrow().getPriority()).hasToString("HIGH");
    }

    @Test
    void process_whenEventIsFiltered_thenReturnsEmpty() {
        assertThat(processor.process(event("promo text should be ignored", "octocat")))
                .isEmpty();
        verifyNoInteractions(summarizationClient);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("promo"));
        properties.getFiltering().setMinLength(10);
        properties.getSummarization().setThreshold(11);
        properties.getPrioritization().setHighKeywords(List.of("long"));
        return properties;
    }

    private static RawLinkUpdateEvent event(String description, String author) {
        return new RawLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111",
                1L,
                "https://github.com/user/repo",
                description,
                author,
                List.of(10L));
    }
}
