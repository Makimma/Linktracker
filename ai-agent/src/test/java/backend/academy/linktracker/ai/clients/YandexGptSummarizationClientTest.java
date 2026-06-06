package backend.academy.linktracker.ai.clients;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.ai.clients.yandex.YandexGptRequestFactory;
import backend.academy.linktracker.ai.configuration.YandexGptConfiguration;
import backend.academy.linktracker.ai.exceptions.SummarizationException;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

class YandexGptSummarizationClientTest {

    private static final String COMPLETION_PATH = "/foundationModels/v1/completion";
    private static final WireMockServer WIRE_MOCK = new WireMockServer(0);

    static {
        WIRE_MOCK.start();
    }

    private YandexGptSummarizationClient client;

    @BeforeEach
    void setUp() {
        configureFor("localhost", WIRE_MOCK.port());
        WIRE_MOCK.resetAll();
        AiAgentProperties properties = properties();
        YandexGptConfiguration configuration = new YandexGptConfiguration();
        client = new YandexGptSummarizationClient(
                configuration.yandexGptApi(configuration.yandexGptRestClient(properties)),
                new YandexGptRequestFactory(properties, "Summarize in two or three sentences."));
    }

    @AfterEach
    void resetWireMock() {
        WIRE_MOCK.resetAll();
    }

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @Test
    void summarize_whenApiReturnsCompletion_thenReturnsTrimmedTextAndSendsExpectedRequest() {
        stubFor(post(urlPathEqualTo(COMPLETION_PATH))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "result": {
                                    "alternatives": [
                                      {
                                        "message": {
                                          "role": "assistant",
                                          "text": "  Concise AI summary.  "
                                        },
                                        "status": "ALTERNATIVE_STATUS_FINAL"
                                      }
                                    ],
                                    "usage": {
                                      "inputTextTokens": "20",
                                      "completionTokens": "6",
                                      "totalTokens": "26"
                                    },
                                    "modelVersion": "latest"
                                  }
                                }
                                """)));

        assertThat(client.summarize("Long source description")).isEqualTo("Concise AI summary.");

        verify(postRequestedFor(urlPathEqualTo(COMPLETION_PATH))
                .withHeader("Authorization", equalTo("Api-Key test-api-key"))
                .withRequestBody(equalToJson("""
                        {
                          "modelUri": "gpt://test-folder/yandexgpt-lite",
                          "completionOptions": {
                            "stream": false,
                            "temperature": 0.2,
                            "maxTokens": "200"
                          },
                          "messages": [
                            {
                              "role": "system",
                              "text": "Summarize in two or three sentences."
                            },
                            {
                              "role": "user",
                              "text": "Long source description"
                            }
                          ]
                        }
                        """)));
    }

    @Test
    void summarize_whenApiReturnsEmptyAlternatives_thenThrowsSummarizationException() {
        stubFor(post(urlPathEqualTo(COMPLETION_PATH))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "result": {
                                    "alternatives": []
                                  }
                                }
                                """)));

        assertThatThrownBy(() -> client.summarize("Long source description"))
                .isInstanceOf(SummarizationException.class)
                .hasMessageContaining("empty summary");
    }

    @Test
    void summarize_whenApiReturnsTooManyRequests_thenPropagatesResponseException() {
        stubFor(post(urlPathEqualTo(COMPLETION_PATH)).willReturn(aResponse().withStatus(429)));

        assertThatThrownBy(() -> client.summarize("Long source description"))
                .isInstanceOf(RestClientResponseException.class)
                .satisfies(exception -> assertThat(((RestClientResponseException) exception)
                                .getStatusCode()
                                .value())
                        .isEqualTo(429));
    }

    @Test
    void summarize_whenApiTimesOut_thenPropagatesRestClientException() {
        stubFor(post(urlPathEqualTo(COMPLETION_PATH))
                .willReturn(aResponse()
                        .withFixedDelay(500)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));

        assertThatThrownBy(() -> client.summarize("Long source description")).isInstanceOf(RestClientException.class);
    }

    private static AiAgentProperties properties() {
        AiAgentProperties properties = new AiAgentProperties();
        AiAgentProperties.Summarization summarization = properties.getSummarization();
        summarization.setApiKey("test-api-key");
        summarization.setFolderId("test-folder");
        summarization.setApiUrl(WIRE_MOCK.baseUrl());
        summarization.setConnectTimeout(Duration.ofSeconds(1));
        summarization.setReadTimeout(Duration.ofMillis(100));
        return properties;
    }
}
