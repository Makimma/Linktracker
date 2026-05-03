package backend.academy.linktracker.scrapper.cache;

import org.springframework.stereotype.Component;

@Component
public class LinksCacheKeyFactory {

    public static final String LINKS_LIST_PREFIX = "links:list:";

    public String linksListKey(Long chatId) {
        return LINKS_LIST_PREFIX + chatId;
    }
}
