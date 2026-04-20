package backend.academy.linktracker.scrapper.handlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackExchangeUserResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StackOverflowLinkUpdateHandlerTest {

    private final StackoverflowClient stackoverflowClient = Mockito.mock(StackoverflowClient.class);
    private final SchedulerProperties schedulerProperties = schedulerProperties();
    private final StackOverflowLinkUpdateHandler handler =
            new StackOverflowLinkUpdateHandler(stackoverflowClient, schedulerProperties);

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
    void fetchUpdates_whenNewAnswerExists_thenReturnsDetectedUpdate() {
        long creationDate = 1_700_000_000L;
        long lastActivityDate = 1_700_000_100L;
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(
                        123L,
                        "Question title",
                        "Question body",
                        "https://stackoverflow.com/questions/123/title",
                        null,
                        1_700_000_000L,
                        new StackExchangeUserResponse(1L, "question-author", null))));
        when(stackoverflowClient.getQuestionAnswers(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of(new StackOverflowAnswerResponse(
                        10L,
                        123L,
                        null,
                        "Answer body",
                        "https://stackoverflow.com/a/10",
                        creationDate,
                        lastActivityDate,
                        new StackExchangeUserResponse(2L, "alice", null))));
        when(stackoverflowClient.getQuestionComments(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of());

        List<DetectedUpdate> result = handler.fetchUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).singleElement().satisfies(update -> {
            assertThat(update.updateTime()).isEqualTo(Instant.ofEpochSecond(lastActivityDate));
            assertThat(update.title()).isEqualTo("Question title");
            assertThat(update.author()).isEqualTo("alice");
            assertThat(update.preview()).isEqualTo("Answer body");
            assertThat(update.url()).isEqualTo("https://stackoverflow.com/a/10");
        });
        verify(stackoverflowClient).getQuestions(List.of(123L));
        verify(stackoverflowClient).getQuestionAnswers(List.of(123L), 1_699_920_000L, 100, "withbody");
        verify(stackoverflowClient).getQuestionComments(List.of(123L), 1_699_920_000L, 100, "withbody");
    }

    @Test
    void fetchUpdates_whenNewCommentExists_thenReturnsDetectedUpdate() {
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(
                        123L,
                        "Question title",
                        "Question body",
                        "https://stackoverflow.com/questions/123/title",
                        null,
                        1_700_000_000L,
                        new StackExchangeUserResponse(1L, "question-author", null))));
        when(stackoverflowClient.getQuestionAnswers(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of());
        when(stackoverflowClient.getQuestionComments(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of(new StackOverflowCommentResponse(
                        20L,
                        123L,
                        "question",
                        "Comment body",
                        "https://stackoverflow.com/posts/comments/20",
                        1_700_000_000L,
                        new StackExchangeUserResponse(3L, "bob", null))));

        List<DetectedUpdate> result = handler.fetchUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).singleElement().satisfies(update -> {
            assertThat(update.updateTime()).isEqualTo(Instant.ofEpochSecond(1_700_000_000L));
            assertThat(update.title()).isEqualTo("Question title");
            assertThat(update.author()).isEqualTo("bob");
            assertThat(update.preview()).isEqualTo("Comment body");
        });
    }

    @Test
    void fetchUpdates_whenQuestionIsMissing_thenReturnsEmpty() {
        when(stackoverflowClient.getQuestions(List.of(123L))).thenReturn(List.of());

        List<DetectedUpdate> result = handler.fetchUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).isEmpty();
    }

    @Test
    void fetchUpdates_whenAnswerPreviewIsLong_thenTruncatesTo200Chars() {
        String longBody = "x".repeat(250);
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(
                        123L,
                        "Question title",
                        "Question body",
                        "https://stackoverflow.com/questions/123/title",
                        null,
                        1_700_000_000L,
                        new StackExchangeUserResponse(1L, "question-author", null))));
        when(stackoverflowClient.getQuestionAnswers(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of(new StackOverflowAnswerResponse(
                        10L,
                        123L,
                        null,
                        longBody,
                        "https://stackoverflow.com/a/10",
                        1_700_000_000L,
                        1_700_000_000L,
                        new StackExchangeUserResponse(2L, "alice", null))));
        when(stackoverflowClient.getQuestionComments(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of());

        List<DetectedUpdate> result = handler.fetchUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result).singleElement().extracting(DetectedUpdate::preview).isEqualTo("x".repeat(200));
    }

    @Test
    void fetchUpdates_whenAnswerBodyContainsHtml_thenRemovesTagsFromPreview() {
        when(stackoverflowClient.getQuestions(List.of(123L)))
                .thenReturn(List.of(new QuestionItem(
                        123L,
                        "Question title",
                        "Question body",
                        "https://stackoverflow.com/questions/123/title",
                        null,
                        1_700_000_000L,
                        new StackExchangeUserResponse(1L, "question-author", null))));
        when(stackoverflowClient.getQuestionAnswers(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of(new StackOverflowAnswerResponse(
                        10L,
                        123L,
                        null,
                        "<p>TEST ONLY &mdash; temporary API answer for integration verification.</p>",
                        "https://stackoverflow.com/a/10",
                        1_700_000_000L,
                        1_700_000_000L,
                        new StackExchangeUserResponse(2L, "alice", null))));
        when(stackoverflowClient.getQuestionComments(List.of(123L), 1_699_920_000L, 100, "withbody"))
                .thenReturn(List.of());

        List<DetectedUpdate> result = handler.fetchUpdates(
                new Link(1L, "https://stackoverflow.com/questions/123/title", Instant.parse("2023-11-14T00:00:00Z")));

        assertThat(result)
                .singleElement()
                .extracting(DetectedUpdate::preview)
                .isEqualTo("TEST ONLY — temporary API answer for integration verification.");
    }

    private static SchedulerProperties schedulerProperties() {
        SchedulerProperties properties = new SchedulerProperties();
        properties.setStackoverflowPageSize(100);
        properties.setPreviewLimit(200);
        return properties;
    }
}
