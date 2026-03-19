package backend.academy.linktracker.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.findAll;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.reset;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnableWireMock
class TelegramBotCommandsBlackboxIntegrationTest {

    @BeforeEach
    void setUp() {
        reset();
        stubFor(post(urlMatching("/tg-chat/\\d+")).willReturn(aResponse().withStatus(200)));
        stubFor(get(urlMatching("/track-session/\\d+/exists"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
                      "exists": false
                    }
                    """)));
        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .atPriority(10)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
                      "ok": true,
                      "result": []
                    }
                    """)));
        stubFor(post(urlMatching("/bot[^/]+/sendMessage"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
                      "ok": true,
                      "result": {
                        "message_id": 1,
                        "chat": {
                          "id": 1,
                          "type": "private"
                        },
                        "date": 1234567890,
                        "text": "ok"
                      }
                    }
                    """)));
    }

    @Test
    void startCommand_whenReceived_thenReturnsWelcomeMessage() {
        long chatId = 1001L;
        stubSingleUpdate(5001, chatId, "/start");

        String text = waitAndExtractSentText(chatId);

        assertThat(text).isEqualTo("Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды");
        verifySingleSendMessage(chatId);
    }

    @Test
    void helpCommand_whenReceived_thenReturnsSupportedCommands() {
        long chatId = 1002L;
        stubSingleUpdate(5002, chatId, "/help");

        String text = waitAndExtractSentText(chatId);

        assertThat(text).contains("/help").contains("/start");
        verifySingleSendMessage(chatId);
    }

    @Test
    void unknownCommand_whenReceived_thenReturnsErrorMessage() {
        long chatId = 1003L;
        stubSingleUpdate(5003, chatId, "/missing");

        String text = waitAndExtractSentText(chatId);

        assertThat(text)
                .isEqualTo("Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд");
        verifySingleSendMessage(chatId);
    }

    private static void stubSingleUpdate(int updateId, long chatId, String messageText) {
        String scenario = "command-" + updateId;
        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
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
                    """.formatted(updateId, chatId, messageText)))
                .willSetStateTo("sent"));

        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .inScenario(scenario)
                .whenScenarioStateIs("sent")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                    {
                      "ok": true,
                      "result": []
                    }
                    """)));
    }

    private static String waitAndExtractSentText(long chatId) {
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(findAll(postRequestedFor(urlMatching("/bot[^/]+/sendMessage"))
                                .withRequestBody(containing("chat_id=" + chatId))))
                        .isNotEmpty());

        List<String> decodedBodies = findAll(postRequestedFor(urlMatching("/bot[^/]+/sendMessage"))
                        .withRequestBody(containing("chat_id=" + chatId)))
                .stream()
                .map(request -> URLDecoder.decode(request.getBodyAsString(), StandardCharsets.UTF_8))
                .toList();

        String firstBody = decodedBodies.getFirst();
        return Arrays.stream(firstBody.split("&"))
                .filter(pair -> pair.startsWith("text="))
                .map(pair -> pair.substring("text=".length()))
                .findFirst()
                .orElseThrow();
    }

    private static void verifySingleSendMessage(long chatId) {
        verify(
                1,
                postRequestedFor(urlMatching("/bot[^/]+/sendMessage"))
                        .withRequestBody(containing("chat_id=" + chatId)));
    }
}
