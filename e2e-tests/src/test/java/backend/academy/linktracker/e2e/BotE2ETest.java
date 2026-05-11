package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.JsonNode;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;

class BotE2ETest extends BaseE2ETest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void updatesEndpoint_whenRequestIsValid_thenReturnsOk() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(botBaseUrl() + "/updates", """
                {
                  "eventId": "11111111-1111-1111-1111-111111111111",
                  "id": 1,
                  "url": "https://github.com/user/repo",
                  "description": "updated",
                  "tgChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        HttpResponse<String> telegramRequests = getWithoutHeaders(telegramMockBaseUrl() + "/__admin/requests");

        assertThat(telegramRequests.statusCode()).isEqualTo(200);
        assertThat(telegramRequests.body()).contains("sendMessage");
        assertThat(telegramRequests.body()).contains("chat_id=1");
    }

    @Test
    void updatesEndpoint_whenRequestIsInvalid_thenReturnsBadRequest() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(botBaseUrl() + "/updates", """
                {
                  "eventId": "11111111-1111-1111-1111-111111111111",
                  "url": "https://github.com/user/repo",
                  "tgChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void trackDialog_whenUserSendsTrackFlow_thenStoresLinkViaScrapper() throws IOException, InterruptedException {
        long chatId = 3001L;
        String link = "https://github.com/user/repo-track-e2e";

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/" + chatId);
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        stubTelegramUpdateSequence(chatId, List.of("/track", link, "work, docs"));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            HttpResponse<String> getLinksResponse =
                    get(scrapperBaseUrl() + "/links", Map.of("Tg-Chat-Id", String.valueOf(chatId)));
            JsonNode json = objectMapper.readTree(getLinksResponse.body());

            assertThat(getLinksResponse.statusCode()).isEqualTo(200);
            assertThat(json.get("size").asInt()).isEqualTo(1);
            assertThat(json.get("links")).hasSize(1);
            assertThat(json.get("links").get(0).get("url").asText()).isEqualTo(link);
        });

        HttpResponse<String> sessionExistsResponse =
                get(scrapperBaseUrl() + "/track-session/" + chatId + "/exists", Map.of());
        JsonNode sessionExistsJson = objectMapper.readTree(sessionExistsResponse.body());

        assertThat(sessionExistsResponse.statusCode()).isEqualTo(200);
        assertThat(sessionExistsJson.get("exists").asBoolean()).isFalse();

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(telegramSendMessageRequestCount())
                .isGreaterThanOrEqualTo(3));
    }
}
