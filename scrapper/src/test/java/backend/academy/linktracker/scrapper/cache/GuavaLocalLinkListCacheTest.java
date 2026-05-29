package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import java.time.Duration;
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

    @Test
    void get_whenTtlExpires_thenReturnsEmpty() {
        LinksCacheProperties properties = new LinksCacheProperties();
        properties.setTtl(Duration.ofMillis(50));
        GuavaLocalLinkListCache shortLivedCache = new GuavaLocalLinkListCache(properties);

        shortLivedCache.put("links:list:1", "{\"size\":0}");

        await().atMost(Duration.ofSeconds(1))
                .untilAsserted(() -> assertThat(shortLivedCache.get("links:list:1"))
                        .isEmpty());
    }
}
