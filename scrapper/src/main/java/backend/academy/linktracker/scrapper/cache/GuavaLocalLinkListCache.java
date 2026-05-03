package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.links-cache.client-side",
        name = "enabled",
        havingValue = "true")
public class GuavaLocalLinkListCache implements LocalLinkListCache {

    private final Cache<String, String> cache;

    public GuavaLocalLinkListCache(LinksCacheProperties properties) {
        this.cache = CacheBuilder.newBuilder()
                .maximumSize(properties.getClientSide().getMaxSize())
                .expireAfterWrite(properties.getTtl())
                .build();
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(cache.getIfPresent(key));
    }

    @Override
    public void put(String key, String json) {
        cache.put(key, json);
    }

    @Override
    public void evict(String key) {
        cache.invalidate(key);
    }

    @Override
    public void clear() {
        cache.invalidateAll();
    }
}
