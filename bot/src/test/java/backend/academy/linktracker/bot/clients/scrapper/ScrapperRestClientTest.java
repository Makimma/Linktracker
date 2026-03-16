package backend.academy.linktracker.bot.clients.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

class ScrapperRestClientTest {

    private final ScrapperRestApi scrapperRestApi = Mockito.mock(ScrapperRestApi.class);
    private final ScrapperRestClient client = new ScrapperRestClient(scrapperRestApi);

    @Test
    void createChat_whenSuccess_thenDelegatesToApi() {
        client.createChat(1L);

        verify(scrapperRestApi).createChat(1L);
    }

    @Test
    void createChat_whenBadRequest_thenThrowsBadRequestException() {
        Mockito.doThrow(httpClientError(HttpStatus.BAD_REQUEST))
                .when(scrapperRestApi)
                .createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid chat id");
    }

    @Test
    void createChat_whenConflict_thenThrowsAlreadyExistsException() {
        Mockito.doThrow(httpClientError(HttpStatus.CONFLICT)).when(scrapperRestApi).createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists");
    }

    @Test
    void createChat_whenTransportFails_thenThrowsUnavailableException() {
        Mockito.doThrow(new RestClientException("down")).when(scrapperRestApi).createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(UnavailableException.class)
                .hasMessage("Scrapper is unavailable");
    }

    @Test
    void getLinks_whenSuccess_thenReturnsResponse() {
        ListLinksResponse response = new ListLinksResponse(
                List.of(new LinkResponse(1L, "https://github.com/user/repo", List.of("work"))), 1);
        when(scrapperRestApi.getLinks(1L)).thenReturn(response);

        ListLinksResponse result = client.getLinks(1L);

        assertThat(result).isSameAs(response);
        verify(scrapperRestApi).getLinks(1L);
    }

    @Test
    void getLinks_whenChatMissing_thenThrowsRequestException() {
        when(scrapperRestApi.getLinks(1L)).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getLinks(1L))
                .isInstanceOf(RequestException.class)
                .hasMessage("Chat doesn't exist");
    }

    @Test
    void chatExists_whenGetLinksSucceeds_thenReturnsTrue() {
        when(scrapperRestApi.getLinks(1L)).thenReturn(new ListLinksResponse(List.of(), 0));

        boolean result = client.chatExists(1L);

        assertThat(result).isTrue();
    }

    @Test
    void chatExists_whenChatMissing_thenReturnsFalse() {
        when(scrapperRestApi.getLinks(1L)).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        boolean result = client.chatExists(1L);

        assertThat(result).isFalse();
    }

    @Test
    void createLink_whenConflict_thenThrowsAlreadyExistsException() {
        AddLinkRequest request = new AddLinkRequest("https://github.com/user/repo", List.of("work"));
        when(scrapperRestApi.createLink(eq(1L), eq(request))).thenThrow(httpClientError(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> client.createLink(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Link already tracked");
    }

    @Test
    void deleteLink_whenNotFound_thenThrowsRequestException() {
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(scrapperRestApi.deleteLink(eq(1L), eq(request))).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.deleteLink(1L, request))
                .isInstanceOf(RequestException.class)
                .hasMessage("Chat or link doesn't exist");
    }

    @Test
    void deleteLink_whenServerError_thenThrowsRequestException() {
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(scrapperRestApi.deleteLink(eq(1L), eq(request)))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThatThrownBy(() -> client.deleteLink(1L, request))
                .isInstanceOf(RequestException.class)
                .hasMessage("Failed to delete link in scrapper");
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
