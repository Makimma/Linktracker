package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.clients.SummarizationClient;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import org.junit.jupiter.api.Test;

class UpdateSummarizerTest {

    private final AiAgentProperties properties = properties();
    private final SummarizationClient summarizationClient = mock(SummarizationClient.class);
    private final UpdateSummarizer updateSummarizer = new UpdateSummarizer(properties, summarizationClient);

    @Test
    void summarize_whenDescriptionIsLongerThanThreshold_thenReturnsAiSummary() {
        String description = "Long enough description";
        when(summarizationClient.summarize(description)).thenReturn("AI summary");

        assertThat(updateSummarizer.summarize(description)).isEqualTo("AI summary");
        verify(summarizationClient).summarize(description);
    }

    @Test
    void summarize_whenDescriptionIsNotLongerThanThreshold_thenReturnsOriginalDescription() {
        String description = "Short text";

        assertThat(updateSummarizer.summarize(description)).isSameAs(description);
        verifyNoInteractions(summarizationClient);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getSummarization().setThreshold(11);
        return properties;
    }
}
