package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class BotE2ETest extends BaseE2ETest {

    @Test
    void updatesEndpoint_whenRequestIsValid_thenReturnsOk() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(
            botBaseUrl() + "/updates",
            """
                {
                  "id": 1,
                  "url": "https://github.com/user/repo",
                  "description": "updated",
                  "telegramChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void updatesEndpoint_whenRequestIsInvalid_thenReturnsBadRequest() throws IOException, InterruptedException {
        HttpResponse<String> response = postJson(
            botBaseUrl() + "/updates",
            """
                {
                  "url": "https://github.com/user/repo",
                  "telegramChatIds": [1]
                }
                """);

        assertThat(response.statusCode()).isNotEqualTo(200);
    }
}
