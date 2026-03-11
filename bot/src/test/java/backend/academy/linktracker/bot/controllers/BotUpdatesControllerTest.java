package backend.academy.linktracker.bot.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.clients.TelegramClient;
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

@WebMvcTest(BotUpdatesController.class)
public class BotUpdatesControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TelegramClient telegramClient;

    @Test
    public void sendNotifications_whenRequestIsValid_thenSendNotifications() throws Exception {
        String body = json("1", "\"https://example.com\"", "\"upd\"", "[10, 20]");

        mvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        verify(telegramClient).sendMessage(10L, "Обновление: https://example.com upd");
        verify(telegramClient).sendMessage(20L, "Обновление: https://example.com upd");
        verifyNoMoreInteractions(telegramClient);
    }

    @ParameterizedTest(name = "{index}: {0}")
    @MethodSource("invalidBodies")
    public void sendNotifications_whenRequestIsNotValid_thenThrowException(String caseName, String body)
            throws Exception {
        mvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.exceptionName").exists())
                .andExpect(jsonPath("$.exceptionMessage").exists())
                .andExpect(jsonPath("$.stacktrace").isArray());

        verifyNoInteractions(telegramClient);
    }

    static Stream<Arguments> invalidBodies() {
        return Stream.of(
                Arguments.of("url without scheme", json("1", "\"example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("url is null", json("1", "null", "\"upd\"", "[10,20]")),
                Arguments.of("id is zero", json("0", "\"https://example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("id is null", json("null", "\"https://example.com\"", "\"upd\"", "[10,20]")),
                Arguments.of("missing id", """
                {
                  "url": "https://example.com",
                  "description": "upd",
                  "tgChatIds": [10, 20]
                }
                """),
                Arguments.of("blank description", json("1", "\"https://example.com\"", "\"\"", "[10,20]")),
                Arguments.of("description is null", json("1", "\"https://example.com\"", "null", "[10,20]")),
                Arguments.of("empty chatIds", json("1", "\"https://example.com\"", "\"upd\"", "[]")),
                Arguments.of("chatIds is null", json("1", "\"https://example.com\"", "\"upd\"", "null")),
                Arguments.of("missing chatIds", """
                {
                  "id": 1,
                  "url": "https://example.com",
                  "description": "upd"
                }
                """),
                Arguments.of("negative chatId", json("1", "\"https://example.com\"", "\"upd\"", "[-1]")),
                Arguments.of("null chatId", json("1", "\"https://example.com\"", "\"upd\"", "[10,null]")),
                Arguments.of("malformed json", "{ \"id\": 1, \"url\": }"));
    }

    private static String json(String id, String url, String description, String chatIds) {
        return """
            {
              "id": %s,
              "url": %s,
              "description": %s,
              "tgChatIds": %s
            }
            """.formatted(id, url, description, chatIds);
    }
}
