package backend.academy.linktracker.scrapper.clients.bot;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

class BotRestClientTest {

    private final BotRestApi botRestApi = Mockito.mock(BotRestApi.class);
    private final BotRestClient client = new BotRestClient(botRestApi);

    @Test
    void sendUpdate_whenPayloadIsValid_thenDelegatesToRestApi() {
        LinkUpdate update = validUpdate();

        client.sendUpdate(update);

        verify(botRestApi).sendNotifications(update);
    }

    @Test
    void sendUpdate_whenClientErrorOccurs_thenThrowsException() {
        LinkUpdate update = validUpdate();
        doThrow(httpClientError(HttpStatus.BAD_REQUEST)).when(botRestApi).sendNotifications(update);

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(HttpClientErrorException.class);
    }

    @Test
    void sendUpdate_whenServerErrorOccurs_thenThrowsException() {
        LinkUpdate update = validUpdate();
        doThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8))
                .when(botRestApi)
                .sendNotifications(update);

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(HttpServerErrorException.class);
    }

    @Test
    void sendUpdate_whenTransportFails_thenThrowsException() {
        LinkUpdate update = validUpdate();
        doThrow(new RestClientException("down")).when(botRestApi).sendNotifications(update);

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(RestClientException.class);
    }

    @Test
    void sendUpdate_whenUnexpectedErrorOccurs_thenThrowsException() {
        LinkUpdate update = validUpdate();
        doThrow(new IllegalStateException("boom")).when(botRestApi).sendNotifications(update);

        assertThatThrownBy(() -> client.sendUpdate(update)).isInstanceOf(IllegalStateException.class);
    }

    private static LinkUpdate validUpdate() {
        return new LinkUpdate(1L, "https://github.com/user/repo", "updated", List.of(1L, 2L));
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
