package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.ai.clients.SummarizationClient;
import backend.academy.linktracker.ai.exceptions.SummarizationException;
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

    @Test
    void summarize_whenAiSummaryIsNotShorterThanDescription_thenThrowsSummarizationException() {
        String description = "Long enough description";
        when(summarizationClient.summarize(description)).thenReturn(description + " with extra text");

        assertThatThrownBy(() -> updateSummarizer.summarize(description))
                .isInstanceOf(SummarizationException.class)
                .hasMessageContaining("shorter");
    }

    @Test
    void summarize_whenAiSummaryIsBlank_thenThrowsSummarizationException() {
        String description = "Long enough description";
        when(summarizationClient.summarize(description)).thenReturn(" ");

        assertThatThrownBy(() -> updateSummarizer.summarize(description))
                .isInstanceOf(SummarizationException.class)
                .hasMessageContaining("shorter");
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getSummarization().setThreshold(11);
        return properties;
    }
}
