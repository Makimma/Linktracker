package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import org.junit.jupiter.api.Test;

class UpdateSummarizerTest {

    private final AiAgentProperties properties = properties();
    private final UpdateSummarizer updateSummarizer = new UpdateSummarizer(properties);

    @Test
    void summarize_whenDescriptionIsLongerThanThreshold_thenReturnsShortenedDescription() {
        assertThat(updateSummarizer.summarize("Long enough description")).isEqualTo("Long enough...");
    }

    @Test
    void summarize_whenDescriptionIsNotLongerThanThreshold_thenReturnsOriginalDescription() {
        String description = "Short text";

        assertThat(updateSummarizer.summarize(description)).isSameAs(description);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getSummarization().setThreshold(11);
        return properties;
    }
}
