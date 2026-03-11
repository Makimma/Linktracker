package backend.academy.linktracker.scrapper.handlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.dto.QuestionItem;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StackoverlfowLinkUpdateHandlerTest {

    private final StackoverflowClient stackoverflowClient = Mockito.mock(StackoverflowClient.class);
    private final StackoverlfowLinkUpdateHandler handler = new StackoverlfowLinkUpdateHandler(stackoverflowClient);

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
    void checkUpdate_whenQuestionExists_thenReturnsLastActivityInstant() {
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(123L, 1_700_000_000L)));

        Optional<Instant> result = handler.checkUpdate("https://stackoverflow.com/questions/123/title");

        assertThat(result).contains(Instant.ofEpochSecond(1_700_000_000L));
        verify(stackoverflowClient).getQuestions(List.of(123L));
    }

    @Test
    void checkUpdate_whenQuestionsListIsEmpty_thenReturnsEmpty() {
        when(stackoverflowClient.getQuestions(List.of(123L))).thenReturn(List.of());

        Optional<Instant> result = handler.checkUpdate("https://stackoverflow.com/questions/123/title");

        assertThat(result).isEmpty();
    }

    @Test
    void checkUpdate_whenUrlIsInvalid_thenReturnsEmptyWithoutCallingClient() {
        Optional<Instant> result = handler.checkUpdate("https://stackoverflow.com/tags/java");

        assertThat(result).isEmpty();
        verify(stackoverflowClient, never()).getQuestions(Mockito.anyList());
    }
}
