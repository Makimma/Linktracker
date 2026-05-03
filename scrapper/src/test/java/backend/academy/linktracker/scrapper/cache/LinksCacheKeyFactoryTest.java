package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LinksCacheKeyFactoryTest {

    private final LinksCacheKeyFactory keyFactory = new LinksCacheKeyFactory();

    @Test
    void linksListKey_returnsNamespacedKey() {
        assertThat(keyFactory.linksListKey(100L)).isEqualTo("links:list:100");
    }
}
