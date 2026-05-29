package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import java.util.Optional;

public interface LinkListCache {
    Optional<ListLinksResponse> get(Long chatId);

    void put(Long chatId, ListLinksResponse response);

    void evict(Long chatId);
}
