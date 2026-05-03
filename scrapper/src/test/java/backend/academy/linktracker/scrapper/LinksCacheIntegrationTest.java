package backend.academy.linktracker.scrapper;

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.cache.LinksCacheKeyFactory;
import backend.academy.linktracker.scrapper.repository.IntegrationRepositoryTestBase;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = {"app.links-cache.enabled=true", "app.links-cache.ttl=1s"})
@AutoConfigureMockMvc
class LinksCacheIntegrationTest extends IntegrationRepositoryTestBase {

    private static final String CHAT_HEADER = "Tg-Chat-Id";
    private static final int VALKEY_PORT = 6379;
    private static final GenericContainer<?> VALKEY =
            new GenericContainer<>(DockerImageName.parse("valkey/valkey:9.0-alpine")).withExposedPorts(VALKEY_PORT);

    static {
        VALKEY.start();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private LinksCacheKeyFactory keyFactory;

    @BeforeEach
    void cleanCache() {
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
    }

    @Test
    void getLinks_whenResponseIsBuilt_thenCachesJsonByTgChatIdWithTtl() throws Exception {
        long chatId = 301L;
        String link = "https://github.com/user/cache-301";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links", hasSize(1)))
                .andExpect(jsonPath("$.links[0].url").value(link));

        String key = cacheKey(chatId);
        String cachedJson = redisTemplate.opsForValue().get(key);
        assertThat(cachedJson).isNotNull();

        var cachedBody = objectMapper.readTree(cachedJson);
        assertThat(cachedBody.get("size").asInt()).isEqualTo(1);
        assertThat(cachedBody.at("/links/0/url").asText()).isEqualTo(link);
        assertThat(redisTemplate.getExpire(key)).isPositive();

        await().atMost(ofSeconds(5))
                .untilAsserted(() -> assertThat(redisTemplate.hasKey(key)).isFalse());
    }

    @Test
    void addLink_whenCacheExists_thenEvictsCachedResponse() throws Exception {
        long chatId = 302L;
        String firstLink = "https://github.com/user/cache-302-first";
        String secondLink = "https://github.com/user/cache-302-second";

        registerChat(chatId);
        addLink(chatId, firstLink).andExpect(status().isOk());
        getLinks(chatId).andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isTrue();

        addLink(chatId, secondLink).andExpect(status().isOk());

        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isFalse();
        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.links", hasSize(2)));
    }

    @Test
    void deleteLink_whenCacheExists_thenEvictsCachedResponse() throws Exception {
        long chatId = 303L;
        String link = "https://github.com/user/cache-303";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        getLinks(chatId).andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isTrue();

        deleteLink(chatId, link).andExpect(status().isOk());

        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isFalse();
        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.links", hasSize(0)));
    }

    @Test
    void getLinks_whenCacheExists_thenReturnsCachedResponseWithoutReadingDatabaseAgain() throws Exception {
        long chatId = 304L;
        String link = "https://github.com/user/cache-304";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links[0].url").value(link));
        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isTrue();

        jdbcTemplate.update("delete from subscription where chat_id = ?", chatId);

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links", hasSize(1)))
                .andExpect(jsonPath("$.links[0].url").value(link));
    }

    @Test
    void deleteChat_whenCacheExists_thenEvictsCachedResponse() throws Exception {
        long chatId = 305L;
        String link = "https://github.com/user/cache-305";

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        getLinks(chatId).andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isTrue();

        deleteChat(chatId).andExpect(status().isOk());

        assertThat(redisTemplate.hasKey(cacheKey(chatId))).isFalse();
    }

    @Test
    void getLinks_whenCachedJsonIsCorrupted_thenRebuildsResponseAndReplacesCache() throws Exception {
        long chatId = 306L;
        String link = "https://github.com/user/cache-306";
        String key = cacheKey(chatId);

        registerChat(chatId);
        addLink(chatId, link).andExpect(status().isOk());
        redisTemplate.opsForValue().set(key, "{");

        getLinks(chatId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links", hasSize(1)))
                .andExpect(jsonPath("$.links[0].url").value(link));

        String refreshedJson = redisTemplate.opsForValue().get(key);
        assertThat(refreshedJson).isNotEqualTo("{");
        assertThat(objectMapper.readTree(refreshedJson).at("/links/0/url").asText())
                .isEqualTo(link);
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

    private String cacheKey(long chatId) {
        return keyFactory.linksListKey(chatId);
    }

    @TestConfiguration
    static class RedisTestConfiguration {

        @Bean
        RedisConnectionFactory redisConnectionFactory() {
            return new LettuceConnectionFactory(VALKEY.getHost(), VALKEY.getMappedPort(VALKEY_PORT));
        }
    }
}
