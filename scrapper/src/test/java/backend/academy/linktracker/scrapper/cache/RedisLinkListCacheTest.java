package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class RedisLinkListCacheTest {

    private static final long CHAT_ID = 100L;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final StringRedisTemplate redisTemplate = Mockito.mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations = Mockito.mock(ValueOperations.class);

    private final LinksCacheProperties properties = new LinksCacheProperties();
    private final RedisLinkListCache cache = new RedisLinkListCache(objectMapper, redisTemplate, properties);

    @Test
    void get_whenRedisReadFails_thenReturnsCacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(String.valueOf(CHAT_ID))).thenThrow(new IllegalStateException("redis unavailable"));

        assertThat(cache.get(CHAT_ID)).isEmpty();
    }

    @Test
    void put_whenRedisWriteFails_thenDoesNotPropagateException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        Mockito.doThrow(new IllegalStateException("redis unavailable"))
                .when(valueOperations)
                .set(anyString(), anyString(), any(Duration.class));

        assertThatCode(() -> cache.put(CHAT_ID, new ListLinksResponse(List.of(), 0)))
                .doesNotThrowAnyException();
    }

    @Test
    void evict_whenRedisDeleteFails_thenDoesNotPropagateException() {
        Mockito.doThrow(new IllegalStateException("redis unavailable"))
                .when(redisTemplate)
                .delete(String.valueOf(CHAT_ID));

        assertThatCode(() -> cache.evict(CHAT_ID)).doesNotThrowAnyException();
    }
}
