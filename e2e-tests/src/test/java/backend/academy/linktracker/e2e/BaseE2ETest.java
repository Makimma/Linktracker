package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.utility.DockerImageName;

abstract class BaseE2ETest {

    protected static final int BOT_PORT = 8080;
    protected static final int SCRAPPER_PORT = 8081;
    protected static final int AI_AGENT_PORT = 8082;
    private static final int TELEGRAM_MOCK_PORT = 8080;
    private static final int GITHUB_MOCK_PORT = 8080;
    private static final Network NETWORK = Network.newNetwork();
    private static final String POSTGRES_ALIAS = "postgres";
    private static final String KAFKA_ALIAS = "kafka";
    private static final String SCHEMA_REGISTRY_ALIAS = "schema-registry";
    private static final String POSTGRES_DB = "link_tracker";
    private static final String POSTGRES_USER = "postgres";
    private static final String POSTGRES_PASSWORD = "postgres";

    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18-alpine")
            .withDatabaseName(POSTGRES_DB)
            .withUsername(POSTGRES_USER)
            .withPassword(POSTGRES_PASSWORD)
            .withNetwork(NETWORK)
            .withNetworkAliases(POSTGRES_ALIAS);

    protected static final GenericContainer<?> TELEGRAM_MOCK = new GenericContainer<>("wiremock/wiremock:3.13.1")
            .withExposedPorts(TELEGRAM_MOCK_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("telegram-mock")
            .waitingFor(Wait.forHttp("/__admin").forStatusCode(200));

    protected static final GenericContainer<?> GITHUB_MOCK = new GenericContainer<>("wiremock/wiremock:3.13.1")
            .withExposedPorts(GITHUB_MOCK_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("github-mock")
            .waitingFor(Wait.forHttp("/__admin").forStatusCode(200));

    protected static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"))
            .withNetwork(NETWORK)
            .withNetworkAliases(KAFKA_ALIAS)
            .withListener(KAFKA_ALIAS + ":19092");

    protected static final GenericContainer<?> SCHEMA_REGISTRY = new GenericContainer<>(
                    DockerImageName.parse("confluentinc/cp-schema-registry:8.1.0"))
            .withNetwork(NETWORK)
            .withNetworkAliases(SCHEMA_REGISTRY_ALIAS)
            .withExposedPorts(8081)
            .dependsOn(KAFKA)
            .withEnv("SCHEMA_REGISTRY_HOST_NAME", SCHEMA_REGISTRY_ALIAS)
            .withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:8081")
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS", "PLAINTEXT://" + KAFKA_ALIAS + ":19092")
            .waitingFor(Wait.forHttp("/subjects").forPort(8081).forStatusCode(200));

    protected static final GenericContainer<?> BOT = new GenericContainer<>(
                    DockerImageName.parse("localhost/link-tracker-bot:latest"))
            .withExposedPorts(BOT_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("bot")
            .withEnv("APP_TELEGRAM_TOKEN", "dummy-token")
            .withEnv("APP_TELEGRAM_URL", "http://telegram-mock:8080/bot")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", KAFKA_ALIAS + ":19092")
            .withEnv("SCHEMA_REGISTRY_URL", "http://" + SCHEMA_REGISTRY_ALIAS + ":8081")
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://" + POSTGRES_ALIAS + ":5432/" + POSTGRES_DB)
            .withEnv("SPRING_DATASOURCE_USERNAME", POSTGRES_USER)
            .withEnv("SPRING_DATASOURCE_PASSWORD", POSTGRES_PASSWORD)
            .withEnv("APP_TELEGRAM_POLLING_ENABLED", "true")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    protected static final GenericContainer<?> AI_AGENT = new GenericContainer<>(
                    DockerImageName.parse("localhost/link-tracker-ai-agent:latest"))
            .withExposedPorts(AI_AGENT_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("ai-agent")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", KAFKA_ALIAS + ":19092")
            .withEnv("SCHEMA_REGISTRY_URL", "http://" + SCHEMA_REGISTRY_ALIAS + ":8081")
            .withEnv("YANDEX_API_KEY", "e2e-unused-api-key")
            .withEnv("YANDEX_FOLDER_ID", "e2e-unused-folder")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    protected static final GenericContainer<?> SCRAPPER = new GenericContainer<>(
                    DockerImageName.parse("localhost/link-tracker-scrapper:latest"))
            .withExposedPorts(SCRAPPER_PORT)
            .withNetwork(NETWORK)
            .withNetworkAliases("scrapper")
            .withEnv("APP_BOT_URL", "http://bot:8080")
            .withEnv("APP_NOTIFICATIONS_TRANSPORT", "kafka")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", KAFKA_ALIAS + ":19092")
            .withEnv("SCHEMA_REGISTRY_URL", "http://" + SCHEMA_REGISTRY_ALIAS + ":8081")
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://" + POSTGRES_ALIAS + ":5432/" + POSTGRES_DB)
            .withEnv("SPRING_DATASOURCE_USERNAME", POSTGRES_USER)
            .withEnv("SPRING_DATASOURCE_PASSWORD", POSTGRES_PASSWORD)
            .withEnv("APP_GITHUB_URL", "http://github-mock:8080")
            .withEnv("APP_LINKS_CACHE_ENABLED", "false")
            .withEnv("MANAGEMENT_HEALTH_REDIS_ENABLED", "false")
            .withEnv("APP_SCHEDULER_DELAY", "1s")
            .withEnv("GITHUB_TOKEN", "dummy-token")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200));

    protected final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void startEnvironment() {
        POSTGRES.start();
        KAFKA.start();
        SCHEMA_REGISTRY.start();
        createKafkaTopics();
        initializeSchema();
        initializeBotSchema();
        Startables.deepStart(TELEGRAM_MOCK, GITHUB_MOCK, AI_AGENT, BOT, SCRAPPER)
                .join();
    }

    @BeforeEach
    void setUpTelegramStubs() throws IOException, InterruptedException {
        resetTelegramMock();
        resetGithubMock();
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

    protected String githubMockBaseUrl() {
        return "http://" + GITHUB_MOCK.getHost() + ":" + GITHUB_MOCK.getMappedPort(GITHUB_MOCK_PORT);
    }

    private void resetTelegramMock() throws IOException, InterruptedException {
        HttpResponse<String> response = postWithoutBody(telegramMockBaseUrl() + "/__admin/reset");
        assertThat(response.statusCode()).isEqualTo(200);
    }

    private void resetGithubMock() throws IOException, InterruptedException {
        HttpResponse<String> response = postWithoutBody(githubMockBaseUrl() + "/__admin/reset");
        assertThat(response.statusCode()).isEqualTo(200);
    }

    protected void stubGithubIssues(String owner, String repo, String updatedAt)
            throws IOException, InterruptedException {
        HttpResponse<String> response =
                postJson(githubMockBaseUrl() + "/__admin/mappings", """
                {
                  "request": {
                    "method": "GET",
                    "urlPath": "/repos/%s/%s/issues"
                  },
                  "response": {
                    "status": 200,
                    "headers": {
                      "Content-Type": "application/json"
                    },
                    "jsonBody": [
                      {
                        "id": 1001,
                        "number": 1,
                        "title": "Kafka e2e issue",
                        "body": "Kafka e2e update body",
                        "html_url": "https://github.com/%s/%s/issues/1",
                        "created_at": "2026-04-24T00:00:00Z",
                        "updated_at": "%s",
                        "user": {
                          "login": "octocat"
                        }
                      }
                    ]
                  }
                }
                """.formatted(owner, repo, owner, repo, updatedAt));

        assertThat(response.statusCode()).isEqualTo(201);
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

    protected void stubTelegramUpdateSequence(long chatId, List<String> messages)
            throws IOException, InterruptedException {
        String scenario = "updates-" + chatId;
        String currentState = "Started";

        for (int i = 0; i < messages.size(); i++) {
            String message = messages.get(i).replace("\\", "\\\\").replace("\"", "\\\"");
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
                    """.formatted(
                            scenario, currentState, nextState, updateId, chatId, message));
            assertThat(response.statusCode()).isEqualTo(201);
            currentState = nextState;
        }

        HttpResponse<String> response =
                postJson(telegramMockBaseUrl() + "/__admin/mappings", """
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
        HttpRequest request =
                HttpRequest.newBuilder().uri(URI.create(url)).GET().build();

        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void initializeSchema() {
        Path masterMigrationPath = resolveMasterMigrationPath();

        try (var connection = POSTGRES.createConnection("")) {
            var database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            try (var liquibase = new Liquibase(
                    masterMigrationPath.getFileName().toString(),
                    new DirectoryResourceAccessor(masterMigrationPath.getParent()),
                    database)) {
                liquibase.update(new Contexts(), new LabelExpression());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to initialize database schema for e2e tests", exception);
        }
    }

    private static void createKafkaTopics() {
        try {
            KAFKA.execInContainer(
                    "/opt/kafka/bin/kafka-topics.sh",
                    "--bootstrap-server",
                    "localhost:9092",
                    "--create",
                    "--if-not-exists",
                    "--topic",
                    "link.raw-updates",
                    "--partitions",
                    "1",
                    "--replication-factor",
                    "1");
            KAFKA.execInContainer(
                    "/opt/kafka/bin/kafka-topics.sh",
                    "--bootstrap-server",
                    "localhost:9092",
                    "--create",
                    "--if-not-exists",
                    "--topic",
                    "link.raw-updates-dlt",
                    "--partitions",
                    "1",
                    "--replication-factor",
                    "1");
            KAFKA.execInContainer(
                    "/opt/kafka/bin/kafka-topics.sh",
                    "--bootstrap-server",
                    "localhost:9092",
                    "--create",
                    "--if-not-exists",
                    "--topic",
                    "link.processed-updates",
                    "--partitions",
                    "1",
                    "--replication-factor",
                    "1");
            KAFKA.execInContainer(
                    "/opt/kafka/bin/kafka-topics.sh",
                    "--bootstrap-server",
                    "localhost:9092",
                    "--create",
                    "--if-not-exists",
                    "--topic",
                    "link.processed-updates-dlt",
                    "--partitions",
                    "1",
                    "--replication-factor",
                    "1");
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to initialize Kafka topics for e2e tests", exception);
        }
    }

    private static Path resolveMasterMigrationPath() {
        Path[] candidates = {Path.of("..", "migrations", "master.xml"), Path.of("migrations", "master.xml")};

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Migration file master.xml was not found");
    }

    private static void initializeBotSchema() {
        Path masterMigrationPath = resolveBotMasterMigrationPath();

        try (var connection = POSTGRES.createConnection("")) {
            var database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            try (var liquibase = new Liquibase(
                    masterMigrationPath.getFileName().toString(),
                    new DirectoryResourceAccessor(masterMigrationPath.getParent()),
                    database)) {
                liquibase.update(new Contexts(), new LabelExpression());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to initialize bot database schema for e2e tests", exception);
        }
    }

    private static Path resolveBotMasterMigrationPath() {
        Path[] candidates = {Path.of("..", "bot-migrations", "master.xml"), Path.of("bot-migrations", "master.xml")};

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Bot migration file master.xml was not found");
    }
}
