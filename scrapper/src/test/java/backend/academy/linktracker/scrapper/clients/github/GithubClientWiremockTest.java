package backend.academy.linktracker.scrapper.clients.github;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.unauthorized;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.configurations.GithubConfiguration;
import backend.academy.linktracker.scrapper.configurations.HttpCircuitBreakerConfiguration;
import backend.academy.linktracker.scrapper.configurations.HttpRetryConfiguration;
import backend.academy.linktracker.scrapper.configurations.ResilientClientHttpRequestInterceptor;
import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.HttpCircuitBreakerProperties;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(GithubClientWiremockTest.TestConfig.class)
@TestPropertySource(
        properties = {
            "app.github.token=test-token",
            "app.github.connect-timeout=1s",
            "app.github.read-timeout=1s",
            "app.http-retry.max-attempts=3",
            "app.http-retry.wait-duration=100ms",
            "app.http-retry.retryable-statuses=500",
            "app.circuit-breaker.sliding-window-size=2",
            "app.circuit-breaker.minimum-required-calls=2",
            "app.circuit-breaker.failure-rate-threshold=100",
            "app.circuit-breaker.permitted-calls-in-half-open-state=1",
            "app.circuit-breaker.wait-duration-in-open-state=1s"
        })
class GithubClientWiremockTest {

    private static final WireMockServer wireMockServer = new WireMockServer(0);

    static {
        wireMockServer.start();
    }

    private GithubClient githubClient;

    @Autowired
    private GithubProperties properties;

    @Autowired
    private HttpRetryProperties retryProperties;

    @Autowired
    private HttpCircuitBreakerProperties circuitBreakerProperties;

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @DynamicPropertySource
    static void githubProperties(DynamicPropertyRegistry registry) {
        registry.add("app.github.url", wireMockServer::baseUrl);
    }

    @BeforeEach
    void setUp() {
        configureFor("localhost", wireMockServer.port());
        wireMockServer.resetAll();
        githubClient = githubClient();
    }

    @AfterEach
    void tearDown() {
        wireMockServer.resetAll();
    }

    @Test
    void getRepositoryIssues_whenApiReturnsIssues_thenParsesResponse() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("state", equalTo("all"))
                .withQueryParam("sort", equalTo("updated"))
                .withQueryParam("direction", equalTo("desc"))
                .withQueryParam("since", equalTo("2026-03-10T09:00:00Z"))
                .withQueryParam("per_page", equalTo("100"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                        [
                          {
                            "id": 1,
                            "number": 42,
                            "title": "Issue title",
                            "body": "Issue body",
                            "html_url": "https://github.com/user/repo/issues/42",
                            "created_at": "2026-03-10T11:00:00Z",
                            "updated_at": "2026-03-10T11:00:00Z",
                            "user": {
                              "login": "alice",
                              "html_url": "https://github.com/alice"
                            }
                          }
                        ]
                        """)));

        List<GithubIssueResponse> result = githubClient.getRepositoryIssues("user", "repo", since, 100);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().title()).isEqualTo("Issue title");
        assertThat(result.getFirst().user().login()).isEqualTo("alice");
        verify(getRequestedFor(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("since", equalTo("2026-03-10T09:00:00Z"))
                .withQueryParam("page", equalTo("1")));
    }

    @Test
    void getRepositoryIssues_whenApiReturnsEmptyArray_thenReturnsEmptyList() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("[]")));

        List<GithubIssueResponse> result =
                githubClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100);

        assertThat(result).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenApiReturnsUnauthorized_thenThrowsExternalApiException() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(unauthorized()));

        assertThatThrownBy(() ->
                        githubClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("authentication failed");
    }

    @Test
    void getRepositoryIssues_whenApiReturnsServerError_thenThrowsExternalApiException() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(serverError()));

        assertThatThrownBy(() ->
                        githubClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status 500");
    }

    @Test
    void getRepositoryIssues_whenRetryableStatusEventuallySucceeds_thenRetriesWithExponentialBackoff() {
        String scenario = "github-retry";
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(serverError())
                .willSetStateTo("second-attempt"));
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("second-attempt")
                .willReturn(serverError())
                .willSetStateTo("success"));
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .inScenario(scenario)
                .whenScenarioStateIs("success")
                .willReturn(okJson("[]")));

        GithubClient retryClient = githubClientWithRetry();
        long startedAt = System.nanoTime();

        List<GithubIssueResponse> result =
                retryClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100);

        assertThat(result).isEmpty();
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isGreaterThanOrEqualTo(Duration.ofMillis(280));
        verify(3, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void getRepositoryIssues_whenStatusIsNotRetryable_thenDoesNotRetry() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(aResponse().withStatus(400)));

        GithubClient retryClient = githubClientWithRetry();

        assertThatThrownBy(() ->
                        retryClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status 400");

        verify(1, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void getRepositoryIssues_whenFailureRateThresholdIsReached_thenCircuitBreakerOpensAndRecovers() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues")).willReturn(serverError()));

        CircuitBreakerTestClient testClient = githubClientWithCircuitBreaker();

        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class);
        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class);

        assertThat(testClient.circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(CallNotPermittedException.class);
        verify(2, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));

        wireMockServer.resetAll();
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues")).willReturn(okJson("[]")));

        await().ignoreExceptionsInstanceOf(CallNotPermittedException.class)
                .atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> {
                    List<GithubIssueResponse> result = testClient
                            .client()
                            .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100);
                    assertThat(result).isEmpty();
                });
        assertThat(testClient.circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        verify(1, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void getRepositoryIssues_whenHalfOpenProbeFails_thenCircuitBreakerReturnsToOpen() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues")).willReturn(serverError()));

        CircuitBreakerTestClient testClient = githubClientWithCircuitBreaker();

        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class);
        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class);
        assertThat(testClient.circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);

        await().atMost(Duration.ofSeconds(3)).untilAsserted(() -> assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class));

        assertThat(testClient.circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThatThrownBy(() -> testClient
                        .client()
                        .getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(CallNotPermittedException.class);
        verify(3, getRequestedFor(urlPathEqualTo("/repos/user/repo/issues")));
    }

    @Test
    void getRepositoryIssues_whenApiRespondsLongerThanReadTimeout_thenThrowsTimeoutError() {
        stubFor(get(urlPathEqualTo("/repos/user/repo/issues"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(aResponse()
                        .withFixedDelay(2_000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        GithubClient timeoutClient = githubClient();
        long startedAt = System.nanoTime();

        assertThatThrownBy(() ->
                        timeoutClient.getRepositoryIssues("user", "repo", Instant.parse("2026-03-10T09:00:00Z"), 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("request failed");

        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(1_900));
    }

    private GithubClient githubClientWithRetry() {
        HttpRetryConfiguration retryConfiguration = new HttpRetryConfiguration();
        ResilientClientHttpRequestInterceptor resilienceInterceptor = new ResilientClientHttpRequestInterceptor(
                retryConfiguration.externalHttpRetry(retryProperties), retryProperties.isEnabled());

        return githubClient(resilienceInterceptor);
    }

    private GithubClient githubClient() {
        return githubClient(null);
    }

    private GithubClient githubClient(ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        GithubConfiguration configuration = new GithubConfiguration();
        return new GithubClient(
                configuration.githubApi(configuration.githubRestClient(properties, resilienceInterceptor)));
    }

    private CircuitBreakerTestClient githubClientWithCircuitBreaker() {
        CircuitBreaker circuitBreaker =
                new HttpCircuitBreakerConfiguration().externalHttpCircuitBreaker(circuitBreakerProperties);

        ResilientClientHttpRequestInterceptor interceptor = new ResilientClientHttpRequestInterceptor(
                Retry.ofDefaults("disabled-retry"), circuitBreaker, false, true);

        return new CircuitBreakerTestClient(githubClient(interceptor), circuitBreaker);
    }

    private record CircuitBreakerTestClient(GithubClient client, CircuitBreaker circuitBreaker) {}

    @TestConfiguration
    @EnableConfigurationProperties({
        GithubProperties.class,
        HttpRetryProperties.class,
        HttpCircuitBreakerProperties.class
    })
    static class TestConfig {}
}
