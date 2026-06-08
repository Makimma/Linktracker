package backend.academy.linktracker.ai.services;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.RawLinkUpdateEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpdateFilterTest {

    private final AiAgentProperties properties = properties();
    private final UpdateFilter updateFilter = new UpdateFilter(properties);

    @Test
    void shouldProcess_whenEventIsValid_thenReturnsTrue() {
        assertThat(updateFilter.shouldProcess(event("Useful update text", "octocat")))
                .isTrue();
    }

    @Test
    void shouldProcess_whenDescriptionContainsStopWord_thenReturnsFalse() {
        assertThat(updateFilter.shouldProcess(event("Useful promo update text", "octocat")))
                .isFalse();
    }

    @Test
    void shouldProcess_whenDescriptionContainsStopWordOnlyAsSubstring_thenReturnsTrue() {
        properties.getFiltering().setStopWords(List.of("ads"));

        assertThat(updateFilter.shouldProcess(event("Useful mads update text", "octocat")))
                .isTrue();
    }

    @Test
    void shouldProcess_whenStopWordIsFollowedByPunctuation_thenReturnsFalse() {
        properties.getFiltering().setStopWords(List.of("ads"));

        assertThat(updateFilter.shouldProcess(event("Useful ads, update text", "octocat")))
                .isFalse();
    }

    @Test
    void shouldProcess_whenAuthorIsExcluded_thenReturnsFalse() {
        assertThat(updateFilter.shouldProcess(event("Useful update text", "bot-user")))
                .isFalse();
    }

    @Test
    void shouldProcess_whenAuthorIsMissing_thenReturnsFalse() {
        assertThat(updateFilter.shouldProcess(event("Useful update text", null)))
                .isFalse();
    }

    @Test
    void shouldProcess_whenDescriptionIsShorterThanMinimum_thenReturnsFalse() {
        assertThat(updateFilter.shouldProcess(event("short", "octocat"))).isFalse();
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("promo"));
        properties.getFiltering().setExcludedAuthors(List.of("bot-user"));
        properties.getFiltering().setMinLength(10);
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
