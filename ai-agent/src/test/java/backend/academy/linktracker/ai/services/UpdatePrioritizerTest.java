package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.prioritization.UpdatePriority;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpdatePrioritizerTest {

    private final UpdatePrioritizer prioritizer = new UpdatePrioritizer(properties());

    @Test
    void prioritize_whenDescriptionContainsHighKeyword_thenReturnsHigh() {
        assertThat(prioritizer.prioritize("Critical bug fix released")).isEqualTo(UpdatePriority.HIGH);
    }

    @Test
    void prioritize_whenDescriptionContainsNoConfiguredKeywords_thenReturnsMedium() {
        assertThat(prioritizer.prioritize("Regular dependency update")).isEqualTo(UpdatePriority.MEDIUM);
    }

    @Test
    void prioritize_whenDescriptionContainsLowKeyword_thenReturnsLow() {
        assertThat(prioritizer.prioritize("Fix typo in README")).isEqualTo(UpdatePriority.LOW);
    }

    @Test
    void prioritize_whenDescriptionContainsHighAndLowKeywords_thenReturnsHigh() {
        assertThat(prioritizer.prioritize("Critical docs update")).isEqualTo(UpdatePriority.HIGH);
    }

    @Test
    void prioritize_whenKeywordIsPartOfAnotherWord_thenDoesNotMatch() {
        assertThat(prioritizer.prioritize("Updated cybersecurity guidance")).isEqualTo(UpdatePriority.MEDIUM);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getPrioritization().setHighKeywords(List.of("critical", "security"));
        properties.getPrioritization().setLowKeywords(List.of("typo", "docs"));
        return properties;
    }
}
