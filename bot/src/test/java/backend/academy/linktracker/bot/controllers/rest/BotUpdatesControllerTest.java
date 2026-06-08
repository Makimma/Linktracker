package backend.academy.linktracker.bot.controllers.rest;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.services.BotUpdatesService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = BotUpdatesController.class, properties = "app.rate-limiting.enabled=false")
public class BotUpdatesControllerTest {

    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BotUpdatesService botUpdatesService;

    @Test
    public void sendNotifications_whenRequestIsValid_thenSendNotifications() throws Exception {
        String body =
                json("\"11111111-1111-1111-1111-111111111111\"", "1", "\"https://example.com\"", "\"upd\"", "[10, 20]");

        mvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        verify(botUpdatesService).sendMessages(EVENT_ID, 1L, "https://example.com", "upd", List.of(10L, 20L));
    }

    @Test
    public void sendNotifications_whenTelegramChatIdIsNegative_thenSendNotifications() throws Exception {
        String body =
                json("\"11111111-1111-1111-1111-111111111111\"", "1", "\"https://example.com\"", "\"upd\"", "[-100]");

        mvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        verify(botUpdatesService).sendMessages(EVENT_ID, 1L, "https://example.com", "upd", List.of(-100L));
    }

    @ParameterizedTest(name = "{index}: {0}")
    @MethodSource("invalidBodies")
    public void sendNotifications_whenRequestIsNotValid_thenThrowException(String body) throws Exception {
        mvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.exceptionName").exists())
                .andExpect(jsonPath("$.exceptionMessage").exists())
                .andExpect(jsonPath("$.stacktrace").isArray());

        verifyNoInteractions(botUpdatesService);
    }

    static Stream<Arguments> invalidBodies() {
        return Stream.of(
                Arguments.of("eventId is null", json("null", "1", "\"https://example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("missing eventId", """
                {
                  "id": 1,
                  "url": "https://example.com",
                  "description": "upd",
                  "author": "octocat",
                  "tgChatIds": [10, 20]
                }
                """),
                Arguments.of("url without scheme", json("1", "\"example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("url is null", json("1", "null", "\"upd\"", "[10,20]")),
                Arguments.of("id is zero", json("0", "\"https://example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("id is null", json("null", "\"https://example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("missing id", """
                {
                  "eventId": "11111111-1111-1111-1111-111111111111",
                  "url": "https://example.com",
                  "description": "upd",
                  "author": "octocat",
                  "tgChatIds": [10, 20]
                }
                """),
                Arguments.of("blank description", json("1", "\"https://example.com\"", "\"\"", "[10,20]")),
                Arguments.of("description is null", json("1", "\"https://example.com\"", "null", "[10,20]")),
                Arguments.of("empty chatIds", json("1", "\"https://example.com\"", "\"upd\"", "[]")),
                Arguments.of("chatIds is null", json("1", "\"https://example.com\"", "\"upd\"", "null")),
                Arguments.of("missing chatIds", """
                {
                  "eventId": "11111111-1111-1111-1111-111111111111",
                  "id": 1,
                  "url": "https://example.com",
                  "description": "upd",
                  "author": "octocat"
                }
                """),
                Arguments.of("missing author", """
                        {
                          "eventId": "11111111-1111-1111-1111-111111111111",
                          "id": 1,
                          "url": "https://example.com",
                          "description": "upd",
                          "tgChatIds": [10, 20]
                        }
                        """),
                Arguments.of("null chatId", json("1", "\"https://example.com\"", "\"upd\"", "[10,null]")),
                Arguments.of("malformed json", "{ \"id\": 1, \"url\": }"));
    }

    private static String json(String id, String url, String description, String chatIds) {
        return json("\"11111111-1111-1111-1111-111111111111\"", id, url, description, chatIds);
    }

    private static String json(String eventId, String id, String url, String description, String chatIds) {
        return """
            {
              "eventId": %s,
              "id": %s,
              "url": %s,
              "description": %s,
              "author": "octocat",
              "tgChatIds": %s
            }
            """.formatted(eventId, id, url, description, chatIds);
    }
}
