package backend.academy.linktracker.scrapper.cache;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import io.lettuce.core.api.push.PushMessage;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;

class ValkeyClientSideTrackingListenerTest {

    private final LocalLinkListCache localCache = Mockito.mock(LocalLinkListCache.class);
    private final ValkeyClientSideTrackingListener listener =
            new ValkeyClientSideTrackingListener(new DataRedisProperties(), localCache);

    @Test
    void handlePushMessage_whenInvalidateContainsKeys_thenEvictsKeys() {
        listener.handlePushMessage(invalidateMessage(List.of("links:list:100", "links:list:200")));

        verify(localCache).evict("links:list:100");
        verify(localCache).evict("links:list:200");
        verify(localCache, never()).clear();
    }

    @Test
    void handlePushMessage_whenInvalidateContainsNoKeys_thenClearsCache() {
        listener.handlePushMessage(invalidateMessage(List.of()));

        verify(localCache).clear();
    }

    @Test
    void handlePushMessage_whenMessageTypeIsNotInvalidate_thenIgnoresMessage() {
        listener.handlePushMessage(new TestPushMessage("tracking-redir-broken", List.of("tracking-redir-broken")));

        verify(localCache, never()).evict(Mockito.anyString());
        verify(localCache, never()).clear();
    }

    private PushMessage invalidateMessage(List<String> keys) {
        return new TestPushMessage("invalidate", List.of("invalidate", keys));
    }

    private record TestPushMessage(String type, List<Object> content) implements PushMessage {

        @Override
        public String getType() {
            return type;
        }

        @Override
        public List<Object> getContent() {
            return content;
        }

        @Override
        public List<Object> getContent(Function<ByteBuffer, Object> decodeFunction) {
            return decode(content, decodeFunction);
        }

        private static List<Object> decode(List<Object> values, Function<ByteBuffer, Object> decodeFunction) {
            return values.stream()
                    .map(value -> decode(value, decodeFunction))
                    .toList();
        }

        private static Object decode(Object value, Function<ByteBuffer, Object> decodeFunction) {
            if (value instanceof String stringValue) {
                return decodeFunction.apply(ByteBuffer.wrap(stringValue.getBytes(StandardCharsets.UTF_8)));
            }
            if (value instanceof List<?> nestedValues) {
                return nestedValues.stream()
                        .map(nestedValue -> decode(nestedValue, decodeFunction))
                        .toList();
            }
            return value;
        }
    }
}
