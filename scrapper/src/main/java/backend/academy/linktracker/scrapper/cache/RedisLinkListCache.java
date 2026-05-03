package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.links-cache", name = "enabled", havingValue = "true")
public class RedisLinkListCache implements LinkListCache {

    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final LinksCacheProperties linksCacheProperties;

    @Override
    public Optional<ListLinksResponse> get(Long chatId) {
        String key = String.valueOf(chatId);
        String json;

        try {
            json = redisTemplate.opsForValue().get(key);
        } catch (Exception ex) {
            log.atWarn().addKeyValue("chatId", chatId).setCause(ex).log("Failed to read links cache");
            return Optional.empty();
        }

        if (json == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(json, ListLinksResponse.class));
        } catch (JsonProcessingException ex) {
            log.atWarn().addKeyValue("chatId", chatId).setCause(ex).log("Failed to deserialize links cache");
            evict(chatId);
            return Optional.empty();
        }
    }

    @Override
    public void put(Long chatId, ListLinksResponse response) {
        String key = String.valueOf(chatId);
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, json, linksCacheProperties.getTtl());
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("payload", response)
                    .setCause(ex)
                    .log("Failed to write links cache");
        }
    }

    @Override
    public void evict(Long chatId) {
        String key = String.valueOf(chatId);
        try {
            redisTemplate.delete(key);
        } catch (Exception ex) {
            log.atWarn().addKeyValue("chatId", chatId).setCause(ex).log("Failed to evict links cache");
        }
    }
}
