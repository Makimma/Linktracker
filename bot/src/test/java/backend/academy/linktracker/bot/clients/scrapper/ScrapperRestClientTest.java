package backend.academy.linktracker.bot.clients.scrapper;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.configuration.HttpResilienceConfiguration;
import backend.academy.linktracker.bot.configuration.HttpRetryConfiguration;
import backend.academy.linktracker.bot.configuration.ResilientClientHttpRequestInterceptor;
import backend.academy.linktracker.bot.configuration.ScrapperRestConfiguration;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.properties.HttpRetryProperties;
import backend.academy.linktracker.bot.properties.ScrapperRestProperties;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import backend.academy.linktracker.bot.responses.ChatExistsResponse;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.responses.TrackSessionExistsResponse;
import backend.academy.linktracker.bot.responses.TrackSessionResponse;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

class ScrapperRestClientTest {

    private final ScrapperRestApi scrapperRestApi = Mockito.mock(ScrapperRestApi.class);
    private final ScrapperRestClient client = new ScrapperRestClient(scrapperRestApi, new ObjectMapper());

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
        Mockito.doThrow(httpClientError(HttpStatus.CONFLICT))
                .when(scrapperRestApi)
                .createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists");
    }

    @Test
    void createChat_whenConflictContainsApiErrorMessage_thenUsesResponseMessage() {
        Mockito.doThrow(httpClientErrorWithMessage(HttpStatus.CONFLICT, "Chat already exists"))
                .when(scrapperRestApi)
                .createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists");
    }

    @Test
    void createChat_whenResourceAccessFails_thenThrowsUnavailableException() {
        Mockito.doThrow(new ResourceAccessException("down"))
                .when(scrapperRestApi)
                .createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(UnavailableException.class)
                .hasMessage("Scrapper is unavailable");
    }

    @Test
    void createChat_whenGenericRestClientFails_thenThrowsRequestException() {
        Mockito.doThrow(new RestClientException("client failure"))
                .when(scrapperRestApi)
                .createChat(1L);

        assertThatThrownBy(() -> client.createChat(1L))
                .isInstanceOf(RequestException.class)
                .hasMessage("Failed to create chat in scrapper");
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
    void getLinks_whenChatMissing_thenThrowsNotFoundException() {
        when(scrapperRestApi.getLinks(1L)).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getLinks(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist");
    }

    @Test
    void deleteChat_whenBadRequest_thenThrowsBadRequestException() {
        Mockito.doThrow(httpClientError(HttpStatus.BAD_REQUEST))
                .when(scrapperRestApi)
                .deleteChat(1L);

        assertThatThrownBy(() -> client.deleteChat(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid chat id");
    }

    @Test
    void chatExists_whenChatExistsEndpointReturnsTrue_thenReturnsTrue() {
        when(scrapperRestApi.chatExists(1L)).thenReturn(new ChatExistsResponse(true));

        boolean result = client.chatExists(1L);

        assertThat(result).isTrue();
    }

    @Test
    void chatExists_whenChatExistsEndpointReturnsFalse_thenReturnsFalse() {
        when(scrapperRestApi.chatExists(1L)).thenReturn(new ChatExistsResponse(false));

        boolean result = client.chatExists(1L);

        assertThat(result).isFalse();
    }

    @Test
    void startTrackSession_whenSuccess_thenReturnsMappedSession() {
        when(scrapperRestApi.startTrackSession(1L))
                .thenReturn(new TrackSessionResponse(1L, TrackStep.WAITING_LINK, null));

        TrackSession result = client.startTrackSession(1L);

        assertThat(result.getChatId()).isEqualTo(1L);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLink()).isNull();
    }

    @Test
    void getTrackSession_whenMissing_thenThrowsNotFoundException() {
        when(scrapperRestApi.getTrackSession(1L))
                .thenThrow(httpClientErrorWithMessage(HttpStatus.NOT_FOUND, "Track session doesn't exist"));

        assertThatThrownBy(() -> client.getTrackSession(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Track session doesn't exist");
    }

    @Test
    void trackSessionExists_whenEndpointReturnsFalse_thenReturnsFalse() {
        when(scrapperRestApi.trackSessionExists(1L)).thenReturn(new TrackSessionExistsResponse(false));

        boolean result = client.trackSessionExists(1L);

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
    void deleteLink_whenNotFound_thenThrowsNotFoundException() {
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(scrapperRestApi.deleteLink(eq(1L), eq(request))).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.deleteLink(1L, request))
                .isInstanceOf(NotFoundException.class)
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

    @Test
    void chatExists_whenScrapperRespondsLongerThanReadTimeout_thenThrowsUnavailableException() {
        WireMockServer wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        try {
            configureFor("localhost", wireMockServer.port());
            stubFor(get(urlPathEqualTo("/tg-chat/1/exists")).willReturn(aResponse().withFixedDelay(1_000)));

            ScrapperRestClient timeoutClient = scrapperRestClient(wireMockServer.baseUrl(), Duration.ofMillis(100));
            long startedAt = System.nanoTime();

            assertThatThrownBy(() -> timeoutClient.chatExists(1L)).isInstanceOf(UnavailableException.class);
            assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(900));
        } finally {
            wireMockServer.stop();
        }
    }

    @Test
    void chatExists_whenRetryableStatusEventuallySucceeds_thenRetries() {
        WireMockServer wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        try {
            configureFor("localhost", wireMockServer.port());
            String scenario = "scrapper-retry";
            stubFor(get(urlPathEqualTo("/tg-chat/1/exists"))
                    .inScenario(scenario)
                    .whenScenarioStateIs(Scenario.STARTED)
                    .willReturn(aResponse().withStatus(500))
                    .willSetStateTo("success"));
            stubFor(get(urlPathEqualTo("/tg-chat/1/exists"))
                    .inScenario(scenario)
                    .whenScenarioStateIs("success")
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody("""
                                    {
                                      "exists": true
                                    }
                                    """)));

            ScrapperRestClient retryClient = scrapperRestClient(
                    wireMockServer.baseUrl(), Duration.ofSeconds(1), 2, Duration.ofMillis(10), List.of(500));

            boolean result = retryClient.chatExists(1L);

            assertThat(result).isTrue();
            WireMock.verify(
                    2, getRequestedFor(urlPathEqualTo("/tg-chat/1/exists")));
        } finally {
            wireMockServer.stop();
        }
    }

    @Test
    void chatExists_whenStatusIsNotRetryable_thenDoesNotRetry() {
        WireMockServer wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        try {
            configureFor("localhost", wireMockServer.port());
            stubFor(get(urlPathEqualTo("/tg-chat/1/exists")).willReturn(aResponse().withStatus(400)));

            ScrapperRestClient retryClient = scrapperRestClient(
                    wireMockServer.baseUrl(), Duration.ofSeconds(1), 3, Duration.ofMillis(10), List.of(500));

            assertThatThrownBy(() -> retryClient.chatExists(1L)).isInstanceOf(BadRequestException.class);
            WireMock.verify(
                    1, getRequestedFor(urlPathEqualTo("/tg-chat/1/exists")));
        } finally {
            wireMockServer.stop();
        }
    }

    private static ScrapperRestClient scrapperRestClient(String url, Duration readTimeout) {
        return scrapperRestClient(url, readTimeout, null);
    }

    private static ScrapperRestClient scrapperRestClient(
            String url, Duration readTimeout, int maxAttempts, Duration waitDuration, List<Integer> retryableStatuses) {
        HttpRetryProperties retryProperties = new HttpRetryProperties();
        retryProperties.setMaxAttempts(maxAttempts);
        retryProperties.setWaitDuration(waitDuration);
        retryProperties.setRetryableStatuses(retryableStatuses);

        HttpRetryConfiguration retryConfiguration = new HttpRetryConfiguration();
        HttpResilienceConfiguration resilienceConfiguration = new HttpResilienceConfiguration();
        ResilientClientHttpRequestInterceptor resilienceInterceptor =
                resilienceConfiguration.resilientClientHttpRequestInterceptor(
                        retryConfiguration.externalHttpRetry(retryProperties), retryProperties);

        return scrapperRestClient(url, readTimeout, resilienceInterceptor);
    }

    private static ScrapperRestClient scrapperRestClient(
            String url, Duration readTimeout, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        ScrapperRestProperties properties = new ScrapperRestProperties();
        properties.setUrl(url);
        properties.setConnectTimeout(Duration.ofSeconds(1));
        properties.setReadTimeout(readTimeout);

        ScrapperRestConfiguration configuration = new ScrapperRestConfiguration();
        return new ScrapperRestClient(
                configuration.scrapperApi(configuration.scrapperRestClient(properties, resilienceInterceptor)),
                new ObjectMapper());
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }

    private static HttpClientErrorException httpClientErrorWithMessage(HttpStatus status, String message) {
        String responseBody = """
                {
                  "description": "error",
                  "code": "%s",
                  "exceptionName": "TestException",
                  "exceptionMessage": "%s",
                  "stacktrace": []
                }
                """.formatted(status.value(), message);
        return HttpClientErrorException.create(
                status,
                status.getReasonPhrase(),
                HttpHeaders.EMPTY,
                responseBody.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);
    }
}
