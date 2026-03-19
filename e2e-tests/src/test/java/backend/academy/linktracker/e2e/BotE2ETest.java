package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class BotE2ETest extends BaseE2ETest {

    @Test
    void updatesEndpoint_whenRequestIsValid_thenReturnsOk() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(botBaseUrl() + "/updates", """
                {
                  "id": 1,
                  "url": "https://github.com/user/repo",
                  "description": "updated",
                  "tgChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        HttpResponse<String> telegramRequests =
            getWithoutHeaders(telegramMockBaseUrl() + "/__admin/requests");

        assertThat(telegramRequests.statusCode()).isEqualTo(200);
        assertThat(telegramRequests.body()).contains("sendMessage");
        assertThat(telegramRequests.body()).contains("chat_id=1");
    }

    @Test
    void updatesEndpoint_whenRequestIsInvalid_thenReturnsBadRequest() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(botBaseUrl() + "/updates", """
                {
                  "url": "https://github.com/user/repo",
                  "tgChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(400);
    }
}
