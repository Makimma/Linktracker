package backend.academy.linktracker.scrapper.cache;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.links-cache.client-side",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true)
public class NoopLocalLinkListCache implements LocalLinkListCache {

    @Override
    public Optional<String> get(String key) {
        return Optional.empty();
    }

    @Override
    public void put(String key, String json) {}

    @Override
    public void evict(String key) {}

    @Override
    public void clear() {}
}
