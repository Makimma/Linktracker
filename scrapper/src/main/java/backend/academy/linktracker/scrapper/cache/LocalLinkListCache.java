package backend.academy.linktracker.scrapper.cache;

import java.util.Optional;

public interface LocalLinkListCache {
    Optional<String> get(String key);

    void put(String key, String json);

    void evict(String key);

    void clear();
}
