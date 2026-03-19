package backend.academy.linktracker.scrapper.clients.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final BotRestClient client = new BotRestClient(botRestApi, new ObjectMapper());

    @Test
    void sendUpdate_whenPayloadIsValid_thenReturnsTrue() {
        LinkUpdate update = validUpdate();

        boolean result = client.sendUpdate(update);

        assertThat(result).isTrue();
        verify(botRestApi).sendNotifications(update);
    }

    @Test
    void sendUpdate_whenPayloadIsInvalid_thenReturnsFalse() {
        boolean result = client.sendUpdate(new LinkUpdate(null, "", "", List.of()));

        assertThat(result).isFalse();
    }

    @Test
    void sendUpdate_whenClientErrorOccurs_thenReturnsFalse() {
        LinkUpdate update = validUpdate();
        doThrow(httpClientError(HttpStatus.BAD_REQUEST)).when(botRestApi).sendNotifications(update);

        boolean result = client.sendUpdate(update);

        assertThat(result).isFalse();
    }

    @Test
    void sendUpdate_whenServerErrorOccurs_thenReturnsFalse() {
        LinkUpdate update = validUpdate();
        doThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8))
                .when(botRestApi)
                .sendNotifications(update);

        boolean result = client.sendUpdate(update);

        assertThat(result).isFalse();
    }

    @Test
    void sendUpdate_whenTransportFails_thenReturnsFalse() {
        LinkUpdate update = validUpdate();
        doThrow(new RestClientException("down")).when(botRestApi).sendNotifications(update);

        boolean result = client.sendUpdate(update);

        assertThat(result).isFalse();
    }

    @Test
    void sendUpdate_whenUnexpectedErrorOccurs_thenReturnsFalse() {
        LinkUpdate update = validUpdate();
        doThrow(new IllegalStateException("boom")).when(botRestApi).sendNotifications(update);

        boolean result = client.sendUpdate(update);

        assertThat(result).isFalse();
    }

    private static LinkUpdate validUpdate() {
        return new LinkUpdate(1L, "https://github.com/user/repo", "updated", List.of(1L, 2L));
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
