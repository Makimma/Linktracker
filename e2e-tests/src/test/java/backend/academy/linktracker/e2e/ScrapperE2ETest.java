package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ScrapperE2ETest extends BaseE2ETest {

    @Test
    void linksEndpoint_whenChatRegisteredAndLinkAdded_thenReturnsTrackedLink() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/1");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo",
                  "tags": ["work"]
                }
                """,
            Map.of("Tg-Chat-Id", "1"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> getLinksResponse = get(
            scrapperBaseUrl() + "/links",
            Map.of("Tg-Chat-Id", "1"));

        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(getLinksResponse.body()).contains("https://github.com/user/repo");
        assertThat(getLinksResponse.body()).contains("\"size\":1");
    }

    @Test
    void linksEndpoint_whenLinkAddedAndDeleted_thenReturnsEmptyList() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/2");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-delete",
                  "tags": ["cleanup"]
                }
                """,
            Map.of("Tg-Chat-Id", "2"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteLinkResponse = deleteJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-delete"
                }
                """,
            Map.of("Tg-Chat-Id", "2"));
        assertThat(deleteLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> getLinksResponse = get(
            scrapperBaseUrl() + "/links",
            Map.of("Tg-Chat-Id", "2"));

        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(getLinksResponse.body()).contains("\"size\":0");
    }

    @Test
    void linksEndpoint_whenDeletingFromUnknownChat_thenReturnsErrorAndKeepsLink() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/3");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-keep",
                  "tags": ["keep"]
                }
                """,
            Map.of("Tg-Chat-Id", "3"));
        assertThat(addLinkResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteLinkResponse = deleteJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-keep"
                }
                """,
            Map.of("Tg-Chat-Id", "999"));
        assertThat(deleteLinkResponse.statusCode()).isNotEqualTo(200);

        HttpResponse<String> getLinksResponse = get(
            scrapperBaseUrl() + "/links",
            Map.of("Tg-Chat-Id", "3"));

        assertThat(getLinksResponse.statusCode()).isEqualTo(200);
        assertThat(getLinksResponse.body()).contains("https://github.com/user/repo-keep");
        assertThat(getLinksResponse.body()).contains("\"size\":1");
    }

    @Test
    void linksEndpoint_whenAddingToUnknownChat_thenReturnsError() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/4");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-missing-chat",
                  "tags": ["missing"]
                }
                """,
            Map.of("Tg-Chat-Id", "404"));

        assertThat(addLinkResponse.statusCode()).isNotEqualTo(200);
    }

    @Test
    void telegramChatEndpoint_whenChatDeleted_thenAddingLinkReturnsError() throws IOException, InterruptedException {
        HttpResponse<String> registerChatResponse = postWithoutBody(scrapperBaseUrl() + "/tg-chat/5");
        assertThat(registerChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> deleteChatResponse = deleteJson(
            scrapperBaseUrl() + "/tg-chat/5",
            "",
            Map.of());
        assertThat(deleteChatResponse.statusCode()).isEqualTo(200);

        HttpResponse<String> addLinkResponse = postJson(
            scrapperBaseUrl() + "/links",
            """
                {
                  "link": "https://github.com/user/repo-after-chat-delete",
                  "tags": ["deleted-chat"]
                }
                """,
            Map.of("Tg-Chat-Id", "5"));

        assertThat(addLinkResponse.statusCode()).isNotEqualTo(200);
    }

    @Test
    void telegramChatEndpoint_whenDeletingUnknownChat_thenReturnsNotFound() throws IOException, InterruptedException {
        HttpResponse<String> deleteChatResponse = deleteJson(
            scrapperBaseUrl() + "/tg-chat/777",
            "",
            Map.of());

        assertThat(deleteChatResponse.statusCode()).isEqualTo(404);
    }
}
