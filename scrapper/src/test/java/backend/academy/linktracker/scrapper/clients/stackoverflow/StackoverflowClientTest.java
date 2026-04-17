package backend.academy.linktracker.scrapper.clients.stackoverflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackExchangePageResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackExchangeUserResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

class StackoverflowClientTest {

    private final StackoverflowApi stackoverflowApi = Mockito.mock(StackoverflowApi.class);
    private final StackoverflowClient client = new StackoverflowClient(stackoverflowApi);

    @Test
    void getQuestions_whenIdsAreEmpty_thenReturnsEmptyList() {
        assertThat(client.getQuestions(List.of())).isEmpty();
    }

    @Test
    void getQuestions_whenResponseIsValid_thenReturnsItems() {
        QuestionItem item = new QuestionItem(123L, null, null, null, null, 1_700_000_000L, null);
        when(stackoverflowApi.getQuestions("123;456", null))
                .thenReturn(new StackExchangePageResponse<>(List.of(item), false, null, null, null));

        List<QuestionItem> result = client.getQuestions(List.of(123L, 456L));

        assertThat(result).containsExactly(item);
        verify(stackoverflowApi).getQuestions("123;456", null);
    }

    @Test
    void getQuestions_whenBodyIsNull_thenThrowsExternalApiException() {
        when(stackoverflowApi.getQuestions("123", null)).thenReturn(null);

        assertThatThrownBy(() -> client.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("empty body");
    }

    @Test
    void getQuestions_whenItemsAreNull_thenThrowsExternalApiException() {
        when(stackoverflowApi.getQuestions("123", null))
                .thenReturn(new StackExchangePageResponse<>(null, false, null, null, null));

        assertThatThrownBy(() -> client.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("empty body");
    }

    @Test
    void getQuestions_whenClientErrorOccurs_thenThrowsExternalApiException() {
        when(stackoverflowApi.getQuestions("123", null)).thenThrow(httpClientError());

        assertThatThrownBy(() -> client.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status");
    }

    @Test
    void getQuestions_whenServerErrorOccurs_thenThrowsExternalApiException() {
        when(stackoverflowApi.getQuestions("123", null))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThatThrownBy(() -> client.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status 500");
    }

    @Test
    void getQuestions_whenTransportFails_thenThrowsExternalApiException() {
        when(stackoverflowApi.getQuestions("123", null)).thenThrow(new RestClientException("down"));

        assertThatThrownBy(() -> client.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("request failed");
    }

    @Test
    void getQuestionAnswers_whenResponseIsValid_thenReturnsItems() {
        StackOverflowAnswerResponse item = new StackOverflowAnswerResponse(
                1L,
                123L,
                "title",
                "body",
                "link",
                1_700_000_000L,
                1_700_000_001L,
                new StackExchangeUserResponse(10L, "alice", "profile"));
        when(stackoverflowApi.getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 1))
                .thenReturn(new StackExchangePageResponse<>(List.of(item), false, null, null, null));

        List<StackOverflowAnswerResponse> result =
                client.getQuestionAnswers(List.of(123L), 1_700_000_000L, 50, "withbody");

        assertThat(result).containsExactly(item);
        verify(stackoverflowApi).getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 1);
    }

    @Test
    void getQuestionComments_whenResponseIsValid_thenReturnsItems() {
        StackOverflowCommentResponse item = new StackOverflowCommentResponse(
                1L,
                123L,
                "question",
                "body",
                "link",
                1_700_000_000L,
                new StackExchangeUserResponse(10L, "alice", "profile"));
        when(stackoverflowApi.getQuestionComments("123", 1_700_000_000L, "desc", "creation", 50, "withbody", 1))
                .thenReturn(new StackExchangePageResponse<>(List.of(item), false, null, null, null));

        List<StackOverflowCommentResponse> result =
                client.getQuestionComments(List.of(123L), 1_700_000_000L, 50, "withbody");

        assertThat(result).containsExactly(item);
        verify(stackoverflowApi).getQuestionComments("123", 1_700_000_000L, "desc", "creation", 50, "withbody", 1);
    }

    @Test
    void getQuestionAnswers_whenSeveralPagesExist_thenReturnsCombinedItems() {
        StackOverflowAnswerResponse first = new StackOverflowAnswerResponse(
                1L, 123L, "title-1", "body-1", "link-1", 1_700_000_000L, 1_700_000_001L, null);
        StackOverflowAnswerResponse second = new StackOverflowAnswerResponse(
                2L, 123L, "title-2", "body-2", "link-2", 1_700_000_002L, 1_700_000_003L, null);
        when(stackoverflowApi.getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 1))
                .thenReturn(new StackExchangePageResponse<>(List.of(first), true, null, null, null));
        when(stackoverflowApi.getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 2))
                .thenReturn(new StackExchangePageResponse<>(List.of(second), false, null, null, null));

        List<StackOverflowAnswerResponse> result =
                client.getQuestionAnswers(List.of(123L), 1_700_000_000L, 50, "withbody");

        assertThat(result).containsExactly(first, second);
        verify(stackoverflowApi).getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 1);
        verify(stackoverflowApi).getQuestionAnswers("123", 1_700_000_000L, "desc", "activity", 50, "withbody", 2);
    }

    private static HttpClientErrorException httpClientError() {
        return HttpClientErrorException.create(
                HttpStatus.BAD_REQUEST,
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8);
    }
}
