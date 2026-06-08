package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.clients.TelegramClient;
import com.example.notification.ProcessedLinkUpdateEvent;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
        classes = BotApplication.class,
        properties = {
            "app.kafka.update-topic=link.processed-updates-delivery-it",
            "app.kafka.max-attempts=3",
            "app.kafka.retry-backoff-ms=100",
            "app.kafka.retry-topic.auto-create=true",
            "app.kafka.retry-topic.partitions=1",
            "app.kafka.retry-topic.replication-factor=1",
            "spring.kafka.consumer.group-id=bot-notifications-delivery-it",
            "spring.kafka.consumer.auto-offset-reset=earliest",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=io.confluent.kafka.serializers.KafkaAvroDeserializer",
            "spring.kafka.consumer.properties.specific.avro.reader=true",
            "spring.kafka.producer.value-serializer=io.confluent.kafka.serializers.KafkaAvroSerializer",
            "app.telegram.polling-enabled=false"
        })
@Import(LinkUpdateKafkaConsumerDeliveryIntegrationTest.KafkaTestConfiguration.class)
class LinkUpdateKafkaConsumerDeliveryIntegrationTest {

    private static final String TOPIC = "link.processed-updates-delivery-it";
    private static final String DLT_TOPIC = TOPIC + "-dlt";
    private static final KafkaContainer KAFKA = KafkaIntegrationTestEnvironment.KAFKA;
    private static final PostgreSQLContainer POSTGRES = KafkaIntegrationTestEnvironment.POSTGRES;

    @MockitoBean
    TelegramClient telegramClient;

    @Autowired
    DataSource dataSource;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add(
                "spring.kafka.properties.schema.registry.url",
                LinkUpdateKafkaConsumerDeliveryIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.producer.properties.schema.registry.url",
                LinkUpdateKafkaConsumerDeliveryIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.consumer.properties.schema.registry.url",
                LinkUpdateKafkaConsumerDeliveryIntegrationTest::schemaRegistryUrl);
    }

    @BeforeEach
    void setUp() throws Exception {
        reset(telegramClient);
        jdbcTemplate.execute("drop table if exists bot_notification_delivery");
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new FileSystemResource(migrationPath()));
        }
    }

    @Test
    void consume_whenTelegramDeliveryFails_thenRetriesFailedChatAndSendsMessageToDlt() throws Exception {
        UUID eventId = UUID.fromString("77777777-7777-7777-7777-777777777777");
        ProcessedLinkUpdateEvent payload = new ProcessedLinkUpdateEvent(
                eventId.toString(),
                7L,
                "https://example.com/retry-delivery",
                "delivery retry",
                "author",
                List.of(10L, 20L),
                "HIGH");
        doThrow(new IllegalStateException("telegram is unavailable"))
                .when(telegramClient)
                .sendMessage(eq(20L), anyString());

        kafkaTemplate().send(TOPIC, "7", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(DLT_TOPIC, "7");

        assertThat(dltRecord.key()).isEqualTo("7");
        verify(telegramClient, timeout(10_000).times(1)).sendMessage(eq(10L), anyString());
        verify(telegramClient, timeout(10_000).times(3)).sendMessage(eq(20L), anyString());
        assertThat(deliveryStatus(eventId, 10L)).isEqualTo("SENT");
        assertThat(deliveryStatus(eventId, 20L)).isEqualTo("FAILED");
        assertThat(deliveryAttempts(eventId, 10L)).isEqualTo(1);
        assertThat(deliveryAttempts(eventId, 20L)).isEqualTo(3);
    }

    private static KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                KafkaAvroSerializer.class,
                AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG,
                schemaRegistryUrl(),
                ProducerConfig.ACKS_CONFIG,
                "all");
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(properties));
    }

    private static ConsumerRecord<String, byte[]> pollRecordByKey(String topic, String key) {
        try (KafkaConsumer<String, byte[]> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(topic));

            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (System.nanoTime() < deadline) {
                var records = consumer.poll(Duration.ofMillis(250));
                for (ConsumerRecord<String, byte[]> record : records) {
                    if (key.equals(record.key())) {
                        return record;
                    }
                }
            }
        }

        throw new AssertionError("Kafka record with key " + key + " was not received from topic " + topic);
    }

    private static KafkaConsumer<String, byte[]> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "link-update-kafka-delivery-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ByteArrayDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private String deliveryStatus(UUID eventId, Long chatId) {
        return jdbcTemplate.queryForObject(
                "select status from bot_notification_delivery where event_id = ? and chat_id = ?",
                String.class,
                eventId,
                chatId);
    }

    private Integer deliveryAttempts(UUID eventId, Long chatId) {
        return jdbcTemplate.queryForObject(
                "select attempts from bot_notification_delivery where event_id = ? and chat_id = ?",
                Integer.class,
                eventId,
                chatId);
    }

    private static Path migrationPath() {
        Path[] candidates = {
            Path.of("..", "bot-migrations", "001-bot-notification-delivery.sql"),
            Path.of("bot-migrations", "001-bot-notification-delivery.sql")
        };

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("bot notification delivery migration was not found");
    }

    private static String schemaRegistryUrl() {
        return KafkaIntegrationTestEnvironment.schemaRegistryUrl();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaTestConfiguration {

        @Bean
        NewTopic linkUpdatesTopic() {
            return new NewTopic(TOPIC, 1, (short) 1);
        }
    }
}
