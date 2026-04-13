package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.JsonNode;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;

class ScrapperE2ETest extends BaseE2ETest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void linksEndpoint_whenChatRegisteredAndLinkAdded_thenReturnsTrackedLink()
            throws IOException, InterruptedException {
        String link = "https://github.com/user/repo";

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/1");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse =
                postJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "%s",
                  "tags": ["work"]
                }
                """.formatted(link), Map.of("Tg-Chat-Id", "1"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> getLinksResponse = get(scrapperBaseUrl() + "/links", Map.of("Tg-Chat-Id", "1"));
        JsonNode json = objectMapper.readTree(getLinksResponse.body());

        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(json.get("size").asInt()).isEqualTo(1);
        assertThat(json.get("links")).hasSize(1);
        assertThat(json.get("links").get(0).get("url").asText()).isEqualTo(link);
    }

    @Test
    void linksEndpoint_whenLinkAddedAndDeleted_thenReturnsEmptyList() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/2");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "https://github.com/user/repo-delete",
                  "tags": ["cleanup"]
                }
                """, Map.of("Tg-Chat-Id", "2"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteLinkResponse =
                deleteJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "https://github.com/user/repo-delete"
                }
                """, Map.of("Tg-Chat-Id", "2"));
        assertThat(deleteLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> getLinksResponse = get(scrapperBaseUrl() + "/links", Map.of("Tg-Chat-Id", "2"));

        JsonNode json = objectMapper.readTree(getLinksResponse.body());
        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(json.get("size").asInt()).isEqualTo(0);
    }

    @Test
    void linksEndpoint_whenDeletingFromUnknownChat_thenReturnsErrorAndKeepsLink()
            throws IOException, InterruptedException {
        String link = "https://github.com/user/repo-keep";

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/3");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse =
                postJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "%s",
                  "tags": ["keep"]
                }
                """.formatted(link), Map.of("Tg-Chat-Id", "3"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteLinkResponse =
                deleteJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "%s"
                }
                """.formatted(link), Map.of("Tg-Chat-Id", "999"));
        assertThat(deleteLinkResponse.statusCode()).isEqualTo(404);

        HttpResponse<String> getLinksResponse = get(scrapperBaseUrl() + "/links", Map.of("Tg-Chat-Id", "3"));
        JsonNode json = objectMapper.readTree(getLinksResponse.body());

        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(json.get("size").asInt()).isEqualTo(1);
        assertThat(json.get("links")).hasSize(1);
        assertThat(json.get("links").get(0).get("url").asText()).isEqualTo(link);
    }

    @Test
    void linksEndpoint_whenAddingToUnknownChat_thenReturnsError() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/4");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "https://github.com/user/repo-missing-chat",
                  "tags": ["missing"]
                }
                """, Map.of("Tg-Chat-Id", "404"));

        assertThat(addLinkResponse.statusCode()).isEqualTo(404);
    }

    @Test
    void telegramChatEndpoint_whenChatDeleted_thenAddingLinkReturnsError() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/5");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteChatResponse = deleteJson(scrapperBaseUrl() + "/tg-chat/5", "", Map.of());
        assertThat(deleteChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(scrapperBaseUrl() + "/links", """
                {
                  "link": "https://github.com/user/repo-after-chat-delete",
                  "tags": ["deleted-chat"]
                }
                """, Map.of("Tg-Chat-Id", "5"));

        assertThat(addLinkResponse.statusCode()).isEqualTo(404);
    }

    @Test
    void telegramChatEndpoint_whenDeletingUnknownChat_thenReturnsNotFound() throws IOException, InterruptedException {
        HttpResponse<String> deleteChatResponse = deleteJson(scrapperBaseUrl() + "/tg-chat/777", "", Map.of());

        assertThat(deleteChatResponse.statusCode()).isEqualTo(404);
    }

    @Test
    void trackSessionEndpoint_whenSessionStarted_thenReturnsWaitingLinkAndExists()
            throws IOException, InterruptedException {
        long chatId = 2001L;

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/" + chatId);
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> startSessionResponse = postWithoutBody(scrapperBaseUrl() + "/track-session/" + chatId);
        JsonNode startJson = objectMapper.readTree(startSessionResponse.body());

        assertThat(startSessionResponse.statusCode()).isEqualTo(200);
        assertThat(startJson.get("chatId").asLong()).isEqualTo(chatId);
        assertThat(startJson.get("step").asText()).isEqualTo("WAITING_LINK");
        assertThat(startJson.get("link").isNull()).isTrue();

        HttpResponse<String> existsResponse = get(scrapperBaseUrl() + "/track-session/" + chatId + "/exists", Map.of());
        JsonNode existsJson = objectMapper.readTree(existsResponse.body());

        assertThat(existsResponse.statusCode()).isEqualTo(200);
        assertThat(existsJson.get("exists").asBoolean()).isTrue();
    }

    @Test
    void trackSessionEndpoint_whenLinkSaved_thenReturnsWaitingTagsAndStoredLink()
            throws IOException, InterruptedException {
        long chatId = 2002L;
        String link = "https://github.com/user/repo-track-session";

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/" + chatId);
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> startSessionResponse = postWithoutBody(scrapperBaseUrl() + "/track-session/" + chatId);
        assertThat(startSessionResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> saveLinkResponse =
                putJson(scrapperBaseUrl() + "/track-session/" + chatId + "/link", """
                {
                  "link": "%s"
                }
                """.formatted(link), Map.of());
        JsonNode saveLinkJson = objectMapper.readTree(saveLinkResponse.body());

        assertThat(saveLinkResponse.statusCode()).isEqualTo(200);
        assertThat(saveLinkJson.get("chatId").asLong()).isEqualTo(chatId);
        assertThat(saveLinkJson.get("step").asText()).isEqualTo("WAITING_TAGS");
        assertThat(saveLinkJson.get("link").asText()).isEqualTo(link);

        HttpResponse<String> getSessionResponse = get(scrapperBaseUrl() + "/track-session/" + chatId, Map.of());
        JsonNode getSessionJson = objectMapper.readTree(getSessionResponse.body());

        assertThat(getSessionResponse.statusCode()).isEqualTo(200);
        assertThat(getSessionJson.get("chatId").asLong()).isEqualTo(chatId);
        assertThat(getSessionJson.get("step").asText()).isEqualTo("WAITING_TAGS");
        assertThat(getSessionJson.get("link").asText()).isEqualTo(link);
    }

    @Test
    void trackSessionEndpoint_whenSessionDeleted_thenExistsReturnsFalse() throws IOException, InterruptedException {
        long chatId = 2003L;

        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/" + chatId);
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> startSessionResponse = postWithoutBody(scrapperBaseUrl() + "/track-session/" + chatId);
        assertThat(startSessionResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteSessionResponse =
                deleteJson(scrapperBaseUrl() + "/track-session/" + chatId, "", Map.of());
        assertThat(deleteSessionResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> existsResponse = get(scrapperBaseUrl() + "/track-session/" + chatId + "/exists", Map.of());
        JsonNode existsJson = objectMapper.readTree(existsResponse.body());

        assertThat(existsResponse.statusCode()).isEqualTo(200);
        assertThat(existsJson.get("exists").asBoolean()).isFalse();
    }
}
