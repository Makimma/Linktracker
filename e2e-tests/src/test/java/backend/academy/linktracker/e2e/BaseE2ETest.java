package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
abstract class BaseE2ETest {

    protected static final int BOT_PORT = 8080;
    protected static final int SCRAPPER_PORT = 8081;
    private static final int TELEGRAM_MOCK_PORT = 8080;
    private static final Network NETWORK = Network.newNetwork();

    @Container
    protected static final GenericContainer<?> TELEGRAM_MOCK = new GenericContainer<>("wiremock/wiremock:3.13.1")
            .withExposedPorts(TELEGRAM_MOCK_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("telegram-mock")
            .waitingFor(Wait.forHttp("/__admin").forStatusCode(200));

    @Container
    protected static final GenericContainer<?> BOT = new GenericContainer<>(
                    DockerImageName.parse("localhost/link-tracker-bot:latest"))
            .withExposedPorts(BOT_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("bot")
            .withEnv("APP_TELEGRAM_TOKEN", "dummy-token")
            .withEnv("APP_TELEGRAM_URL", "http://telegram-mock:8080/bot")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("APP_TELEGRAM_POLLING_ENABLED", "true")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    @Container
    protected static final GenericContainer<?> SCRAPPER = new GenericContainer<>(
                    DockerImageName.parse("localhost/link-tracker-scrapper:latest"))
            .withExposedPorts(SCRAPPER_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("scrapper")
            .withEnv("APP_BOT_URL", "http://bot:8080")
            .withEnv("GITHUB_TOKEN", "dummy-token")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    protected final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUpTelegramStubs() throws IOException, InterruptedException {
        resetTelegramMock();
        stubTelegramGetUpdatesEmpty();
        stubTelegramSendMessage();
    }

    protected static String botBaseUrl() {
        return "http://" + BOT.getHost() + ":" + BOT.getMappedPort(BOT_PORT);
    }

    protected static String scrapperBaseUrl() {
        return "http://" + SCRAPPER.getHost() + ":" + SCRAPPER.getMappedPort(SCRAPPER_PORT);
    }

    protected String telegramMockBaseUrl() {
        return "http://" + TELEGRAM_MOCK.getHost() + ":" + TELEGRAM_MOCK.getMappedPort(TELEGRAM_MOCK_PORT);
    }

    private void resetTelegramMock() throws IOException, InterruptedException {
        HttpResponse<String> response = postWithoutBody(telegramMockBaseUrl() + "/__admin/reset");
        assertThat(response.statusCode()).isEqualTo(200);
    }

    private void stubTelegramSendMessage() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(telegramMockBaseUrl() + "/__admin/mappings", """
                {
                  "request": {
                    "method": "POST",
                    "urlPathPattern": "/bot.*/sendMessage"
                  },
                  "response": {
                    "status": 200,
                    "headers": {
                      "Content-Type": "application/json"
                    },
                    "jsonBody": {
                      "ok": true,
                      "result": {
                        "message_id": 1,
                        "date": 1234567890,
                        "chat": {
                          "id": 1,
                          "type": "private"
                        },
                        "text": "ok"
                      }
                    }
                  }
                }
                """);

        assertThat(response.statusCode()).isEqualTo(201);
    }

    protected void stubTelegramUpdateSequence(long chatId, List<String> messages) throws IOException, InterruptedException {
        String scenario = "updates-" + chatId;
        String currentState = "Started";

        for (int i = 0; i < messages.size(); i++) {
            String message = messages.get(i)
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"");
            String nextState = "step-" + i;
            int updateId = 10_000 + i;

            HttpResponse<String> response = postJson(telegramMockBaseUrl() + "/__admin/mappings", """
                    {
                      "priority": 1,
                      "scenarioName": "%s",
                      "requiredScenarioState": "%s",
                      "newScenarioState": "%s",
                      "request": {
                        "method": "POST",
                        "urlPathPattern": "/bot.*/getUpdates"
                      },
                      "response": {
                        "status": 200,
                        "headers": {
                          "Content-Type": "application/json"
                        },
                        "jsonBody": {
                          "ok": true,
                          "result": [
                            {
                              "update_id": %d,
                              "message": {
                                "message_id": 1,
                                "chat": {
                                  "id": %d,
                                  "type": "private"
                                },
                                "date": 1234567890,
                                "text": "%s"
                              }
                            }
                          ]
                        }
                      }
                    }
                    """.formatted(scenario, currentState, nextState, updateId, chatId, message));
            assertThat(response.statusCode()).isEqualTo(201);
            currentState = nextState;
        }

        HttpResponse<String> response = postJson(telegramMockBaseUrl() + "/__admin/mappings", """
                {
                  "priority": 1,
                  "scenarioName": "%s",
                  "requiredScenarioState": "%s",
                  "request": {
                    "method": "POST",
                    "urlPathPattern": "/bot.*/getUpdates"
                  },
                  "response": {
                    "status": 200,
                    "headers": {
                      "Content-Type": "application/json"
                    },
                    "jsonBody": {
                      "ok": true,
                      "result": []
                    }
                  }
                }
                """.formatted(scenario, currentState));
        assertThat(response.statusCode()).isEqualTo(201);
    }

    protected int telegramSendMessageRequestCount() throws IOException, InterruptedException {
        HttpResponse<String> response = getWithoutHeaders(telegramMockBaseUrl() + "/__admin/requests");
        assertThat(response.statusCode()).isEqualTo(200);
        return objectMapper.readTree(response.body()).get("requests").size();
    }

    private void stubTelegramGetUpdatesEmpty() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(telegramMockBaseUrl() + "/__admin/mappings", """
                {
                  "priority": 10,
                  "request": {
                    "method": "POST",
                    "urlPathPattern": "/bot.*/getUpdates"
                  },
                  "response": {
                    "status": 200,
                    "headers": {
                      "Content-Type": "application/json"
                    },
                    "jsonBody": {
                      "ok": true,
                      "result": []
                    }
                  }
                }
                """);

        assertThat(response.statusCode()).isEqualTo(201);
    }

    protected HttpResponse<String> postJson(String url, String body) throws IOException, InterruptedException {
        return postJson(url, body, Map.of());
    }

    protected HttpResponse<String> postJson(String url, String body, Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json");

        headers.forEach(builder::header);

        HttpRequest request =
                builder.POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> postWithoutBody(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> get(String url, Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder().uri(URI.create(url)).GET();
        headers.forEach(builder::header);

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> deleteJson(String url, String body, Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json");

        headers.forEach(builder::header);

        HttpRequest request = builder.method("DELETE", HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> putJson(String url, String body, Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json");

        headers.forEach(builder::header);

        HttpRequest request =
                builder.PUT(HttpRequest.BodyPublishers.ofString(body)).build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> getWithoutHeaders(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .build();

        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
