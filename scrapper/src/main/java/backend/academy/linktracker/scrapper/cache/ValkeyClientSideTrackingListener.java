package backend.academy.linktracker.scrapper.cache;

import static io.lettuce.core.TrackingArgs.Builder.enabled;

import io.lettuce.core.RedisChannelHandler;
import io.lettuce.core.RedisConnectionStateListener;
import io.lettuce.core.RedisURI;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.push.PushMessage;
import io.lettuce.core.cluster.RedisClusterClient;
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection;
import io.lettuce.core.codec.StringCodec;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.links-cache",
        name = {"enabled", "client-side.enabled"},
        havingValue = "true")
public class ValkeyClientSideTrackingListener {

    private static final String INVALIDATE_MESSAGE_TYPE = "invalidate";

    private final DataRedisProperties redisProperties;
    private final LocalLinkListCache localCache;

    private RedisClusterClient client;
    private StatefulRedisClusterConnection<String, String> connection;
    private RedisConnectionStateListener connectionStateListener;
    private final Object trackingMonitor = new Object();

    @PostConstruct
    void start() {
        List<RedisURI> nodes = clusterNodes();
        client = RedisClusterClient.create(nodes);

        connection = client.connect();
        connection.addListener((node, message) -> handlePushMessage(message));
        enableTracking();

        connectionStateListener = new TrackingConnectionStateListener();
        client.addListener(connectionStateListener);
    }

    @PreDestroy
    void stop() {
        if (connection != null) {
            connection.close();
        }
        if (client != null) {
            if (connectionStateListener != null) {
                client.removeListener(connectionStateListener);
            }
            client.shutdown();
        }
    }

    void handlePushMessage(PushMessage message) {
        if (!INVALIDATE_MESSAGE_TYPE.equals(message.getType())) {
            return;
        }

        List<Object> content = message.getContent(this::decode);
        if (content.size() < 2 || !(content.get(1) instanceof List<?> keys) || keys.isEmpty()) {
            localCache.clear();
            return;
        }

        keys.forEach(this::evictKey);
    }

    private void enableTracking() {
        if (connection == null) {
            return;
        }

        synchronized (trackingMonitor) {
            try {
                connection.sync().upstream().commands().clientTracking(enabled(false));

                TrackingArgs trackingArgs =
                        enabled().bcast().prefixes(LinksCacheKeyFactory.LINKS_LIST_PREFIX);
                connection.sync().upstream().commands().clientTracking(trackingArgs);
                log.info(
                        "Enabled Valkey client-side cache tracking for prefix {}",
                        LinksCacheKeyFactory.LINKS_LIST_PREFIX);
            } catch (Exception ex) {
                localCache.clear();
                log.atWarn().setCause(ex).log("Failed to enable Valkey client-side cache tracking");
            }
        }
    }

    private List<RedisURI> clusterNodes() {
        DataRedisProperties.Cluster cluster = redisProperties.getCluster();
        if (cluster == null || cluster.getNodes() == null || cluster.getNodes().isEmpty()) {
            throw new IllegalStateException("Valkey client-side cache tracking requires spring.data.redis.cluster.nodes");
        }

        return cluster.getNodes().stream().map(this::toRedisUri).toList();
    }

    private RedisURI toRedisUri(String node) {
        String[] parts = node.split(":", 2);
        if (parts.length != 2) {
            throw new IllegalStateException("Redis cluster node must use host:port format: " + node);
        }

        RedisURI.Builder builder = RedisURI.builder()
                .withHost(parts[0])
                .withPort(Integer.parseInt(parts[1]))
                .withTimeout(redisTimeout());

        if (redisProperties.getUsername() != null && redisProperties.getPassword() != null) {
            builder.withAuthentication(redisProperties.getUsername(), redisProperties.getPassword());
        } else if (redisProperties.getPassword() != null) {
            builder.withPassword(redisProperties.getPassword().toCharArray());
        }

        return builder.build();
    }

    private Duration redisTimeout() {
        return redisProperties.getTimeout() == null ? Duration.ofSeconds(2) : redisProperties.getTimeout();
    }

    private Object decode(ByteBuffer buffer) {
        return StringCodec.UTF8.decodeValue(buffer);
    }

    private void evictKey(Object key) {
        if (key instanceof String stringKey) {
            localCache.evict(stringKey);
        } else if (key instanceof ByteBuffer buffer) {
            localCache.evict(StringCodec.UTF8.decodeValue(buffer));
        } else {
            localCache.clear();
        }
    }

    private class TrackingConnectionStateListener implements RedisConnectionStateListener {

        @Override
        public void onRedisConnected(RedisChannelHandler<?, ?> connection, SocketAddress socketAddress) {
            CompletableFuture.runAsync(ValkeyClientSideTrackingListener.this::enableTracking);
        }

        @Override
        public void onRedisDisconnected(RedisChannelHandler<?, ?> connection) {
            localCache.clear();
        }

        @Override
        public void onRedisExceptionCaught(RedisChannelHandler<?, ?> connection, Throwable cause) {
            localCache.clear();
            log.atWarn().setCause(cause).log("Valkey client-side cache tracking connection failed");
        }
    }
}
