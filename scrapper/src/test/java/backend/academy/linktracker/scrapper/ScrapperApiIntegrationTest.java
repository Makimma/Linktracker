package backend.academy.linktracker.scrapper;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.repository.IntegrationRepositoryTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ScrapperApiIntegrationTest extends IntegrationRepositoryTestBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String CHAT_HEADER = "Tg-Chat-Id";

    @Test
    void linksEndpoint_whenChatRegisteredAndLinkAdded_thenReturnsTrackedLink() throws Exception {
        long chatId = 101L;
        String link = "https://github.com/user/repo-101";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links", hasSize(1)))
                .andExpect(jsonPath("$.links[0].url").value(link));
    }

    @Test
    void linksEndpoint_whenLinkAddedAndDeleted_thenReturnsEmptyList() throws Exception {
        long chatId = 102L;
        String link = "https://github.com/user/repo-102";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        deleteLink(chatId, link).andExpect(status().isOk());

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.links", hasSize(0)));
    }

    @Test
    void linksEndpoint_whenDeletingFromUnknownChat_thenReturnsErrorAndKeepsLink() throws Exception {
        long existingChatId = 103L;
        long missingChatId = 999L;
        String link = "https://github.com/user/repo-103";

        registerChat(existingChatId);
        addLink(existingChatId, link).andExpect(status().isOk());

        deleteLink(missingChatId, link).andExpect(status().isNotFound());

        getLinks(existingChatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links", hasSize(1)))
                .andExpect(jsonPath("$.links[0].url").value(link));
    }

    @Test
    void linksEndpoint_whenAddingToUnknownChat_thenReturnsError() throws Exception {
        long existingChatId = 104L;
        long missingChatId = 204L;
        String link = "https://github.com/user/repo-104";

        registerChat(existingChatId);

        addLink(missingChatId, link).andExpect(status().isNotFound());
    }

    @Test
    void telegramChatEndpoint_whenChatDeleted_thenAddingLinkReturnsError() throws Exception {
        long chatId = 105L;
        String link = "https://github.com/user/repo-105";

        registerChat(chatId);
        deleteChat(chatId).andExpect(status().isOk());

        addLink(chatId, link).andExpect(status().isNotFound());
    }

    @Test
    void telegramChatEndpoint_whenDeletingUnknownChat_thenReturnsNotFound() throws Exception {
        deleteChat(106L).andExpect(status().isNotFound());
    }

    @Test
    void telegramChatEndpoint_whenChatDeleted_thenRemovesSubscriptions() throws Exception {
        long chatId = 107L;
        String link = "https://github.com/user/repo-107";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        deleteChat(chatId).andExpect(status().isOk());
        registerChat(chatId);

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.links", hasSize(0)));

        addLink(chatId, link).andExpect(status().isOk());
    }

    private void registerChat(long chatId) throws Exception {
        mockMvc.perform(post("/tg-chat/{id}", chatId)).andExpect(status().isOk());
    }

    private ResultActions deleteChat(long chatId) throws Exception {
        return mockMvc.perform(delete("/tg-chat/{id}", chatId));
    }

    private ResultActions getLinks(long chatId) throws Exception {
        return mockMvc.perform(get("/links").header(CHAT_HEADER, chatId));
    }

    private ResultActions addLink(long chatId, String link) throws Exception {
        String body = """
            {
              "link": "%s",
              "tags": ["work"]
            }
            """.formatted(link);

        return mockMvc.perform(post("/links")
                .header(CHAT_HEADER, chatId)
                .contentType(APPLICATION_JSON)
                .content(body));
    }

    private ResultActions deleteLink(long chatId, String link) throws Exception {
        String body = """
            {
              "link": "%s"
            }
            """.formatted(link);

        return mockMvc.perform(delete("/links")
                .header(CHAT_HEADER, chatId)
                .contentType(APPLICATION_JSON)
                .content(body));
    }
}
