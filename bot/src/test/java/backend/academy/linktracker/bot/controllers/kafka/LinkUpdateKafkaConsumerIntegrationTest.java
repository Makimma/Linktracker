package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import com.example.notification.ProcessedLinkUpdateEvent;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroDeserializerConfig;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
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
            "app.kafka.update-topic=link.processed-updates-it",
            "app.kafka.max-attempts=3",
            "app.kafka.retry-backoff-ms=100",
            "app.kafka.retry-topic.auto-create=true",
            "app.kafka.retry-topic.partitions=1",
            "app.kafka.retry-topic.replication-factor=1",
            "spring.kafka.consumer.auto-offset-reset=earliest",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=io.confluent.kafka.serializers.KafkaAvroDeserializer",
            "spring.kafka.consumer.properties.specific.avro.reader=true",
            "spring.kafka.producer.value-serializer=io.confluent.kafka.serializers.KafkaAvroSerializer",
            "app.telegram.polling-enabled=false"
        })
@Import(LinkUpdateKafkaConsumerIntegrationTest.KafkaTestConfiguration.class)
class LinkUpdateKafkaConsumerIntegrationTest {

    private static final String TOPIC = "link.processed-updates-it";
    private static final String DLT_TOPIC = TOPIC + "-dlt";
    private static final KafkaContainer KAFKA = KafkaIntegrationTestEnvironment.KAFKA;
    private static final PostgreSQLContainer POSTGRES = KafkaIntegrationTestEnvironment.POSTGRES;

    @MockitoBean
    BotUpdatesService botUpdatesService;

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add(
                "spring.kafka.properties.schema.registry.url",
                LinkUpdateKafkaConsumerIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.producer.properties.schema.registry.url",
                LinkUpdateKafkaConsumerIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.consumer.properties.schema.registry.url",
                LinkUpdateKafkaConsumerIntegrationTest::schemaRegistryUrl);
    }

    @BeforeEach
    void resetMocks() {
        reset(botUpdatesService);
    }

    @Test
    void consume_whenKafkaMessageIsValid_thenDelegatesToBotUpdatesService() throws Exception {
        KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate = kafkaTemplate();

        kafkaTemplate
                .send(
                        TOPIC,
                        "1",
                        new ProcessedLinkUpdateEvent(
                                "11111111-1111-1111-1111-111111111111",
                                1L,
                                "https://example.com",
                                "updated",
                                "author",
                                List.of(10L, 20L),
                                "HIGH"))
                .get();

        verify(botUpdatesService, timeout(10_000))
                .sendMessages(
                        UUID.fromString("11111111-1111-1111-1111-111111111111"),
                        1L,
                        "https://example.com",
                        "updated",
                        List.of(10L, 20L));
    }

    @Test
    void consume_whenSeveralKafkaMessagesAreValid_thenDelegatesEachMessage() throws Exception {
        KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate = kafkaTemplate();

        kafkaTemplate
                .send(
                        TOPIC,
                        "2",
                        new ProcessedLinkUpdateEvent(
                                "22222222-2222-2222-2222-222222222222",
                                2L,
                                "https://example.com/first",
                                "first update",
                                "author",
                                List.of(10L),
                                "HIGH"))
                .get();
        kafkaTemplate
                .send(
                        TOPIC,
                        "3",
                        new ProcessedLinkUpdateEvent(
                                "33333333-3333-3333-3333-333333333333",
                                3L,
                                "https://example.com/second",
                                "second update",
                                "author",
                                List.of(20L, 30L),
                                "HIGH"))
                .get();

        verify(botUpdatesService, timeout(10_000))
                .sendMessages(
                        UUID.fromString("22222222-2222-2222-2222-222222222222"),
                        2L,
                        "https://example.com/first",
                        "first update",
                        List.of(10L));
        verify(botUpdatesService, timeout(10_000))
                .sendMessages(
                        UUID.fromString("33333333-3333-3333-3333-333333333333"),
                        3L,
                        "https://example.com/second",
                        "second update",
                        List.of(20L, 30L));
    }

    @Test
    void consume_whenTelegramChatIdIsNegative_thenDelegatesMessage() throws Exception {
        KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate = kafkaTemplate();

        kafkaTemplate
                .send(
                        TOPIC,
                        "negative-chat",
                        new ProcessedLinkUpdateEvent(
                                "55555555-5555-5555-5555-555555555555",
                                5L,
                                "https://example.com/group",
                                "group update",
                                "author",
                                List.of(-100L),
                                "HIGH"))
                .get();

        verify(botUpdatesService, timeout(10_000))
                .sendMessages(
                        UUID.fromString("55555555-5555-5555-5555-555555555555"),
                        5L,
                        "https://example.com/group",
                        "group update",
                        List.of(-100L));
    }

    @Test
    void consume_whenPayloadIsMalformed_thenSendsMessageDirectlyToDlt() throws Exception {
        KafkaTemplate<String, byte[]> kafkaTemplate = byteArrayKafkaTemplate();
        byte[] payload = {1, 2, 3, 4};

        kafkaTemplate.send(TOPIC, "malformed", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(DLT_TOPIC, "malformed");

        assertThat(dltRecord.key()).isEqualTo("malformed");
        assertThat(dltRecord.value()).containsExactly(payload);
        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenPayloadIsInvalid_thenSendsMessageDirectlyToDlt() throws Exception {
        KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate = kafkaTemplate();
        ProcessedLinkUpdateEvent payload = new ProcessedLinkUpdateEvent(
                "11111111-1111-1111-1111-111111111111", 0L, "example.com", "", "author", List.of(), "HIGH");

        kafkaTemplate.send(TOPIC, "invalid", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(DLT_TOPIC, "invalid");
        ProcessedLinkUpdateEvent dltEvent = deserializeAvro(dltRecord.value());

        assertThat(dltRecord.key()).isEqualTo("invalid");
        assertThat(dltEvent).isEqualTo(payload);
        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenBotUpdatesServiceFails_thenRetriesAndSendsMessageToDlt() throws Exception {
        KafkaTemplate<String, ProcessedLinkUpdateEvent> kafkaTemplate = kafkaTemplate();
        ProcessedLinkUpdateEvent payload = new ProcessedLinkUpdateEvent(
                "44444444-4444-4444-4444-444444444444",
                4L,
                "https://example.com/retry",
                "retry update",
                "author",
                List.of(40L),
                "HIGH");
        doThrow(new IllegalStateException("telegram is unavailable"))
                .when(botUpdatesService)
                .sendMessages(
                        UUID.fromString("44444444-4444-4444-4444-444444444444"),
                        4L,
                        "https://example.com/retry",
                        "retry update",
                        List.of(40L));

        kafkaTemplate.send(TOPIC, "retry", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(DLT_TOPIC, "retry");
        ProcessedLinkUpdateEvent dltEvent = deserializeAvro(dltRecord.value());

        assertThat(dltRecord.key()).isEqualTo("retry");
        assertThat(dltEvent).isEqualTo(payload);
        verify(botUpdatesService, timeout(10_000).times(3))
                .sendMessages(
                        UUID.fromString("44444444-4444-4444-4444-444444444444"),
                        4L,
                        "https://example.com/retry",
                        "retry update",
                        List.of(40L));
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

    private static KafkaTemplate<String, byte[]> byteArrayKafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                ByteArraySerializer.class,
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
                "link-update-kafka-consumer-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ByteArrayDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private static ProcessedLinkUpdateEvent deserializeAvro(byte[] payload) {
        try (KafkaAvroDeserializer deserializer = new KafkaAvroDeserializer()) {
            deserializer.configure(
                    Map.of(
                            AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG,
                            schemaRegistryUrl(),
                            KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG,
                            true),
                    false);
            return (ProcessedLinkUpdateEvent) deserializer.deserialize(DLT_TOPIC, payload);
        }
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
