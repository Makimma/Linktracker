package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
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
    private final LinksCacheKeyFactory keyFactory = new LinksCacheKeyFactory();
    private final LocalLinkListCache localCache = Mockito.mock(LocalLinkListCache.class);
    private final RedisLinkListCache cache =
            new RedisLinkListCache(objectMapper, redisTemplate, properties, keyFactory, localCache);

    @Test
    void get_whenRedisReadFails_thenReturnsCacheMiss() {
        String key = keyFactory.linksListKey(CHAT_ID);
        when(localCache.get(key)).thenReturn(Optional.empty());
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(key)).thenThrow(new IllegalStateException("redis unavailable"));

        assertThat(cache.get(CHAT_ID)).isEmpty();
    }

    @Test
    void get_whenLocalCacheHasValue_thenDoesNotReadRedis() throws Exception {
        String key = keyFactory.linksListKey(CHAT_ID);
        String json = objectMapper.writeValueAsString(new ListLinksResponse(List.of(), 0));
        when(localCache.get(key)).thenReturn(Optional.of(json));

        Optional<ListLinksResponse> response = cache.get(CHAT_ID);

        assertThat(response).isPresent();
        assertThat(response.orElseThrow().size()).isZero();
        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void get_whenRedisHasValue_thenWarmsLocalCache() throws Exception {
        String key = keyFactory.linksListKey(CHAT_ID);
        String json = objectMapper.writeValueAsString(new ListLinksResponse(List.of(), 0));
        when(localCache.get(key)).thenReturn(Optional.empty());
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(key)).thenReturn(json);

        Optional<ListLinksResponse> response = cache.get(CHAT_ID);

        assertThat(response).isPresent();
        verify(localCache).put(key, json);
    }

    @Test
    void put_whenRedisWriteFails_thenDoesNotPropagateException() {
        String key = keyFactory.linksListKey(CHAT_ID);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        Mockito.doThrow(new IllegalStateException("redis unavailable"))
                .when(valueOperations)
                .set(anyString(), anyString(), any(Duration.class));

        assertThatCode(() -> cache.put(CHAT_ID, new ListLinksResponse(List.of(), 0)))
                .doesNotThrowAnyException();
        verify(localCache, never()).put(anyString(), anyString());
    }

    @Test
    void put_whenRedisWriteSucceeds_thenUpdatesLocalCache() throws Exception {
        String key = keyFactory.linksListKey(CHAT_ID);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        ListLinksResponse response = new ListLinksResponse(List.of(), 0);

        cache.put(CHAT_ID, response);

        verify(localCache).put(key, objectMapper.writeValueAsString(response));
    }

    @Test
    void evict_whenRedisDeleteFails_thenDoesNotPropagateException() {
        String key = keyFactory.linksListKey(CHAT_ID);
        Mockito.doThrow(new IllegalStateException("redis unavailable"))
                .when(redisTemplate)
                .delete(key);

        assertThatCode(() -> cache.evict(CHAT_ID)).doesNotThrowAnyException();
        verify(localCache).evict(key);
    }
}
