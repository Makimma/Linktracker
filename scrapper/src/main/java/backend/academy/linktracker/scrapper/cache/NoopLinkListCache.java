package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.links-cache", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoopLinkListCache implements LinkListCache {

    @Override
    public Optional<ListLinksResponse> get(Long chatId) {
        return Optional.empty();
    }

    @Override
    public void put(Long chatId, ListLinksResponse response) {}

    @Override
    public void evict(Long chatId) {}
}
