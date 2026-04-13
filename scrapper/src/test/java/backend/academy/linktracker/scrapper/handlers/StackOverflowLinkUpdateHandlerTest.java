package backend.academy.linktracker.scrapper.handlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.responses.QuestionItem;
import backend.academy.linktracker.scrapper.responses.StackExchangeUserResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StackOverflowLinkUpdateHandlerTest {

    private final StackoverflowClient stackoverflowClient = Mockito.mock(StackoverflowClient.class);
    private final StackOverflowLinkUpdateHandler handler = new StackOverflowLinkUpdateHandler(stackoverflowClient);

    @Test
    void supports_whenUrlIsStackoverflowQuestion_thenReturnsTrue() {
        assertThat(handler.supports("https://stackoverflow.com/questions/123/title"))
                .isTrue();
        assertThat(handler.supports("https://www.stackoverflow.com/questions/123/"))
                .isTrue();
    }

    @Test
    void supports_whenUrlIsNotStackoverflowQuestion_thenReturnsFalse() {
        assertThat(handler.supports("http://stackoverflow.com/questions/123")).isFalse();
        assertThat(handler.supports("https://stackoverflow.com/tags/java")).isFalse();
        assertThat(handler.supports("https://github.com/user/repo")).isFalse();
        assertThat(handler.supports("bad-url")).isFalse();
    }

    @Test
    void checkUpdates_whenQuestionExists_thenReturnsLastActivityInstant() {
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(
                        123L, "Question title", "Question body", "https://stackoverflow.com/questions/123/title",
                        null, 1_700_000_000L, new StackExchangeUserResponse(1L, "alice", null))));

        List<DetectedUpdate> result = handler.checkUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).singleElement().extracting(DetectedUpdate::updateTime)
                .isEqualTo(Instant.ofEpochSecond(1_700_000_000L));
        verify(stackoverflowClient).getQuestions(List.of(123L));
    }

    @Test
    void checkUpdates_whenQuestionsListIsEmpty_thenReturnsEmpty() {
        when(stackoverflowClient.getQuestions(List.of(123L))).thenReturn(List.of());

        List<DetectedUpdate> result = handler.checkUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).isEmpty();
    }
}
