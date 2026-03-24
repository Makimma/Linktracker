package backend.academy.linktracker.scrapper.clients.stackoverflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.responses.QuestionItem;
import backend.academy.linktracker.scrapper.responses.StackExchangePageResponse;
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
        QuestionItem item = new QuestionItem(123L, 1_700_000_000L);
        when(stackoverflowApi.getQuestions("123;456"))
                .thenReturn(new StackExchangePageResponse<>(List.of(item), false));

        List<QuestionItem> result = client.getQuestions(List.of(123L, 456L));

        assertThat(result).containsExactly(item);
        verify(stackoverflowApi).getQuestions("123;456");
    }

    @Test
    void getQuestions_whenBodyIsNull_thenReturnsEmptyList() {
        when(stackoverflowApi.getQuestions("123")).thenReturn(null);

        assertThat(client.getQuestions(List.of(123L))).isEmpty();
    }

    @Test
    void getQuestions_whenItemsAreNull_thenReturnsEmptyList() {
        when(stackoverflowApi.getQuestions("123")).thenReturn(new StackExchangePageResponse<>(null, false));

        assertThat(client.getQuestions(List.of(123L))).isEmpty();
    }

    @Test
    void getQuestions_whenClientErrorOccurs_thenReturnsEmptyList() {
        when(stackoverflowApi.getQuestions("123")).thenThrow(httpClientError());

        assertThat(client.getQuestions(List.of(123L))).isEmpty();
    }

    @Test
    void getQuestions_whenServerErrorOccurs_thenReturnsEmptyList() {
        when(stackoverflowApi.getQuestions("123"))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThat(client.getQuestions(List.of(123L))).isEmpty();
    }

    @Test
    void getQuestions_whenTransportFails_thenReturnsEmptyList() {
        when(stackoverflowApi.getQuestions("123")).thenThrow(new RestClientException("down"));

        assertThat(client.getQuestions(List.of(123L))).isEmpty();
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
