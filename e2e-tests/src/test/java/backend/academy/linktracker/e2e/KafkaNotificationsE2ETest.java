package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.JsonNode;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;

class KafkaNotificationsE2ETest extends BaseE2ETest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void linkUpdate_whenGithubHasFreshIssue_thenScrapperSendsNotificationThroughKafkaToBot()
            throws IOException, InterruptedException {
        long chatId = 4001L;
        String owner = "user";
        String repo = "repo-kafka-e2e";
        String link = "https://github.com/" + owner + "/" + repo;

        stubGithubIssues(owner, repo, "2999-01-01T00:00:00Z");

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/" + chatId);
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
                scrapperBaseUrl() + "/links", """
                {
                  "link": "%s",
                  "tags": ["kafka"]
                }
                """.formatted(link), Map.of("Tg-Chat-Id", String.valueOf(chatId)));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            HttpResponse<String> telegramRequests = getWithoutHeaders(telegramMockBaseUrl() + "/__admin/requests");

            assertThat(telegramRequests.statusCode()).isEqualTo(200);
            JsonNode requests = objectMapper.readTree(telegramRequests.body()).get("requests");

            assertThat(requests)
                    .as("Telegram WireMock requests: %s", telegramRequests.body())
                    .anySatisfy(request -> {
                        assertThat(request.get("request").get("url").asText()).contains("sendMessage");
                        String decodedBody = decodeFormBody(request);
                        assertThat(decodedBody).contains("chat_id=" + chatId);
                        assertThat(decodedBody).contains(link);
                        assertThat(decodedBody).contains("Kafka e2e issue");
                        assertThat(decodedBody).contains("Kafka e2e update body");
                        assertThat(decodedBody).contains("octocat");
                    });
        });
    }

    private String decodeFormBody(JsonNode request) {
        String body = request.get("request").path("body").asText();
        return URLDecoder.decode(body, StandardCharsets.UTF_8);
    }
}
