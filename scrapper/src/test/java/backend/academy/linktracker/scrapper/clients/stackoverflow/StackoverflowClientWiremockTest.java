package backend.academy.linktracker.scrapper.clients.stackoverflow;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.configurations.HttpResilienceConfiguration;
import backend.academy.linktracker.scrapper.configurations.HttpRetryConfiguration;
import backend.academy.linktracker.scrapper.configurations.ResilientClientHttpRequestInterceptor;
import backend.academy.linktracker.scrapper.configurations.StackoverflowConfiguration;
import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.properties.HttpRetryProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

class StackoverflowClientWiremockTest {

    private WireMockServer wireMockServer;
    private StackoverflowClient stackoverflowClient;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        configureFor("localhost", wireMockServer.port());

        RestClient restClient =
                RestClient.builder().baseUrl(wireMockServer.baseUrl()).build();

        StackoverflowApi stackoverflowApi = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(StackoverflowApi.class);

        stackoverflowClient = new StackoverflowClient(stackoverflowApi);
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void getQuestions_whenApiReturnsItems_thenParsesResponse() {
        stubFor(get(urlPathEqualTo("/questions/123")).willReturn(okJson("""
                        {
                          "items": [
                            {
                              "question_id": 123,
                              "title": "Question title",
                              "body": "Question body",
                              "link": "https://stackoverflow.com/questions/123/title",
                              "creation_date": 1700000000,
                              "owner": {
                                "user_id": 10,
                                "display_name": "alice",
                                "link": "https://stackoverflow.com/users/10/alice"
                              }
                            }
                          ],
                          "has_more": false
                        }
                        """)));

        List<QuestionItem> result = stackoverflowClient.getQuestions(List.of(123L));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().title()).isEqualTo("Question title");
        assertThat(result.getFirst().owner().displayName()).isEqualTo("alice");
    }

    @Test
    void getQuestionAnswers_whenApiReturnsItems_thenParsesResponseAndSendsExpectedQueryParams() {
        stubFor(get(urlPathEqualTo("/questions/123/answers"))
                .withQueryParam("fromdate", equalTo("1700000000"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("sort", equalTo("activity"))
                .withQueryParam("pagesize", equalTo("50"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                        {
                          "items": [
                            {
                              "answer_id": 1,
                              "question_id": 123,
                              "title": "Answer title",
                              "body": "Answer body",
                              "link": "https://stackoverflow.com/a/1",
                              "creation_date": 1700000000,
                              "last_activity_date": 1700000001,
                              "owner": {
                                "user_id": 10,
                                "display_name": "alice",
                                "link": "https://stackoverflow.com/users/10/alice"
                              }
                            }
                          ],
                          "has_more": false
                        }
                        """)));

        List<StackOverflowAnswerResponse> result =
                stackoverflowClient.getQuestionAnswers(List.of(123L), 1_700_000_000L, 50, "withbody");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().body()).isEqualTo("Answer body");
        verify(getRequestedFor(urlPathEqualTo("/questions/123/answers"))
                .withQueryParam("fromdate", equalTo("1700000000"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("sort", equalTo("activity"))
                .withQueryParam("pagesize", equalTo("50"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("page", equalTo("1")));
    }

    @Test
    void getQuestionComments_whenApiReturnsItems_thenParsesResponseAndSendsExpectedQueryParams() {
        stubFor(get(urlPathEqualTo("/questions/123/comments"))
                .withQueryParam("fromdate", equalTo("1700000000"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("pagesize", equalTo("50"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(okJson("""
                        {
                          "items": [
                            {
                              "comment_id": 1,
                              "post_id": 123,
                              "post_type": "question",
                              "body": "Comment body",
                              "link": "https://stackoverflow.com/posts/comments/1",
                              "creation_date": 1700000000,
                              "owner": {
                                "user_id": 10,
                                "display_name": "alice",
                                "link": "https://stackoverflow.com/users/10/alice"
                              }
                            }
                          ],
                          "has_more": false
                        }
                        """)));

        List<StackOverflowCommentResponse> result =
                stackoverflowClient.getQuestionComments(List.of(123L), 1_700_000_000L, 50, "withbody");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().body()).isEqualTo("Comment body");
        verify(getRequestedFor(urlPathEqualTo("/questions/123/comments"))
                .withQueryParam("fromdate", equalTo("1700000000"))
                .withQueryParam("order", equalTo("desc"))
                .withQueryParam("sort", equalTo("creation"))
                .withQueryParam("pagesize", equalTo("50"))
                .withQueryParam("filter", equalTo("withbody"))
                .withQueryParam("page", equalTo("1")));
    }

    @Test
    void getQuestionAnswers_whenApiReturnsServerError_thenThrowsExternalApiException() {
        stubFor(get(urlPathEqualTo("/questions/123/answers")).willReturn(serverError()));

        assertThatThrownBy(() -> stackoverflowClient.getQuestionAnswers(List.of(123L), 1_700_000_000L, 50, "withbody"))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status 500");
    }

    @Test
    void getQuestions_whenRetryableStatusEventuallySucceeds_thenRetriesAndKeepsDefaultQueryParams() {
        String scenario = "stackoverflow-retry";
        stubFor(get(urlPathEqualTo("/questions/123"))
                .inScenario(scenario)
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(serverError())
                .willSetStateTo("success"));
        stubFor(get(urlPathEqualTo("/questions/123"))
                .inScenario(scenario)
                .whenScenarioStateIs("success")
                .willReturn(okJson("""
                        {
                          "items": [],
                          "has_more": false
                        }
                        """)));

        StackoverflowClient retryClient =
                stackoverflowClient(Duration.ofSeconds(1), 2, Duration.ofMillis(10), List.of(500));

        List<QuestionItem> result = retryClient.getQuestions(List.of(123L));

        assertThat(result).isEmpty();
        verify(2, getRequestedFor(urlPathEqualTo("/questions/123")).withQueryParam("site", equalTo("stackoverflow")));
    }

    @Test
    void getQuestions_whenApiRespondsLongerThanReadTimeout_thenThrowsTimeoutError() {
        stubFor(get(urlPathEqualTo("/questions/123"))
                .willReturn(aResponse()
                        .withFixedDelay(1_000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "items": [],
                                  "has_more": false
                                }
                                """)));

        StackoverflowClient timeoutClient = stackoverflowClient(Duration.ofMillis(100));
        long startedAt = System.nanoTime();

        assertThatThrownBy(() -> timeoutClient.getQuestions(List.of(123L)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("request failed");

        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(900));
    }

    private StackoverflowClient stackoverflowClient(Duration readTimeout) {
        return stackoverflowClient(readTimeout, null);
    }

    private StackoverflowClient stackoverflowClient(
            Duration readTimeout, int maxAttempts, Duration waitDuration, List<Integer> retryableStatuses) {
        HttpRetryProperties retryProperties = new HttpRetryProperties();
        retryProperties.setMaxAttempts(maxAttempts);
        retryProperties.setWaitDuration(waitDuration);
        retryProperties.setRetryableStatuses(retryableStatuses);

        HttpRetryConfiguration retryConfiguration = new HttpRetryConfiguration();
        HttpResilienceConfiguration resilienceConfiguration = new HttpResilienceConfiguration();
        ResilientClientHttpRequestInterceptor resilienceInterceptor =
                resilienceConfiguration.resilientClientHttpRequestInterceptor(
                        retryConfiguration.externalHttpRetry(retryProperties), retryProperties);

        return stackoverflowClient(readTimeout, resilienceInterceptor);
    }

    private StackoverflowClient stackoverflowClient(
            Duration readTimeout, ResilientClientHttpRequestInterceptor resilienceInterceptor) {
        StackoverflowProperties properties = new StackoverflowProperties();
        properties.setUrl(wireMockServer.baseUrl());
        properties.setSite("stackoverflow");
        properties.setConnectTimeout(Duration.ofSeconds(1));
        properties.setReadTimeout(readTimeout);

        StackoverflowConfiguration configuration = new StackoverflowConfiguration();
        return new StackoverflowClient(
                configuration.stackoverflowApi(configuration.stackoverflowRestClient(properties, resilienceInterceptor)));
    }
}
