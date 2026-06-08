package backend.academy.linktracker.scrapper.clients.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.reset;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.configurations.BotRestConfiguration;
import backend.academy.linktracker.scrapper.configurations.HttpRetryConfiguration;
import backend.academy.linktracker.scrapper.configurations.ResilientClientHttpRequestInterceptor;
import backend.academy.linktracker.scrapper.properties.BotRestProperties;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

@SpringJUnitConfig(BotRestClientTest.TestConfig.class)
@TestPropertySource(
        properties = {
            "app.bot.connect-timeout=1s",
            "app.bot.read-timeout=1s",
            "app.http-retry.max-attempts=3",
            "app.http-retry.wait-duration=10ms",
            "app.http-retry.retryable-statuses=500"
        })
class BotRestClientTest {

    private static final WireMockServer wireMockServer = new WireMockServer(0);

    static {
        wireMockServer.start();
    }

    private final BotRestApi botRestApi = Mockito.mock(BotRestApi.class);
    private final BotRestClient client = new BotRestClient(botRestApi);

    @Autowired
    private BotRestProperties properties;

    @Autowired
    private HttpRetryProperties retryProperties;

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @DynamicPropertySource
    static void botProperties(DynamicPropertyRegistry registry) {
        registry.add("app.bot.url", wireMockServer::baseUrl);
    }

    @BeforeEach
    void setUp() {
        configureFor("localhost", wireMockServer.port());
        reset();
    }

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

    @Test
    void sendUpdate_whenBotRespondsLongerThanReadTimeout_thenThrowsTimeoutError() {
        stubFor(post(urlPathEqualTo("/updates")).willReturn(aResponse().withFixedDelay(2_000)));

        BotRestClient timeoutClient = botRestClient();
        long startedAt = System.nanoTime();

        assertThatThrownBy(() -> timeoutClient.sendUpdate(validUpdate())).isInstanceOf(RestClientException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(1_900));
    }

    @Test
    void sendUpdate_whenRetryableStatusEventuallySucceeds_thenRetries() {
        String scenario = "bot-update-retry";
        stubFor(post(urlPathEqualTo("/updates"))
                .inScenario(scenario)
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("success"));
        stubFor(post(urlPathEqualTo("/updates"))
                .inScenario(scenario)
                .whenScenarioStateIs("success")
                .willReturn(aResponse().withStatus(200)));

        BotRestClient retryClient = botRestClientWithRetry();

        retryClient.sendUpdate(validUpdate());

        WireMock.verify(2, postRequestedFor(urlPathEqualTo("/updates")));
    }

    @Test
    void sendUpdate_whenStatusIsNotRetryable_thenDoesNotRetry() {
        stubFor(post(urlPathEqualTo("/updates")).willReturn(aResponse().withStatus(400)));

        BotRestClient retryClient = botRestClientWithRetry();

        assertThatThrownBy(() -> retryClient.sendUpdate(validUpdate())).isInstanceOf(HttpClientErrorException.class);
        WireMock.verify(1, postRequestedFor(urlPathEqualTo("/updates")));
    }

    private static LinkUpdate validUpdate() {
        return new LinkUpdate(1L, "https://github.com/user/repo", "updated", "octocat", List.of(1L, 2L));
    }

    private BotRestClient botRestClientWithRetry() {
        HttpRetryConfiguration retryConfiguration = new HttpRetryConfiguration();
        ResilientClientHttpRequestInterceptor resilienceInterceptor = new ResilientClientHttpRequestInterceptor(
                retryConfiguration.externalHttpRetry(retryProperties), retryProperties.isEnabled());

        return botRestClient(resilienceInterceptor);
    }

    private BotRestClient botRestClient() {
        return botRestClient(null);
    }

    private BotRestClient botRestClient(ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        BotRestConfiguration configuration = new BotRestConfiguration();
        return new BotRestClient(configuration.botApi(configuration.botRestClient(properties, resilienceInterceptor)));
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }

    @TestConfiguration
    @EnableConfigurationProperties({BotRestProperties.class, HttpRetryProperties.class})
    static class TestConfig {}
}
