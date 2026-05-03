package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import org.junit.jupiter.api.Test;

class GuavaLocalLinkListCacheTest {

    private final GuavaLocalLinkListCache cache = new GuavaLocalLinkListCache(new LinksCacheProperties());

    @Test
    void get_whenValueWasPut_thenReturnsValue() {
        cache.put("links:list:1", "{\"size\":0}");

        assertThat(cache.get("links:list:1")).contains("{\"size\":0}");
    }

    @Test
    void evict_whenValueExists_thenRemovesValue() {
        cache.put("links:list:1", "{\"size\":0}");

        cache.evict("links:list:1");

        assertThat(cache.get("links:list:1")).isEmpty();
    }

    @Test
    void clear_whenValuesExist_thenRemovesAllValues() {
        cache.put("links:list:1", "{\"size\":0}");
        cache.put("links:list:2", "{\"size\":1}");

        cache.clear();

        assertThat(cache.get("links:list:1")).isEmpty();
        assertThat(cache.get("links:list:2")).isEmpty();
    }
}
