package backend.academy.linktracker.ai.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.AiAgentApplication;
import backend.academy.linktracker.ai.clients.SummarizationClient;
import backend.academy.linktracker.ai.exceptions.SummarizationException;
import com.example.notification.ProcessedLinkUpdateEvent;
import com.example.notification.RawLinkUpdateEvent;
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
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(
        classes = AiAgentApplication.class,
        properties = {
            "app.kafka.raw-topic=link.raw-updates-ai-it",
            "app.kafka.processed-topic=link.processed-updates-ai-it",
            "app.kafka.max-attempts=3",
            "app.kafka.retry-backoff-ms=100",
            "app.kafka.retry-topic.auto-create=true",
            "app.kafka.retry-topic.partitions=1",
            "app.kafka.retry-topic.replication-factor=1",
            "spring.kafka.consumer.group-id=ai-agent-it",
            "spring.kafka.consumer.auto-offset-reset=earliest",
            "spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=io.confluent.kafka.serializers.KafkaAvroDeserializer",
            "spring.kafka.consumer.properties.specific.avro.reader=true",
            "spring.kafka.producer.value-serializer=io.confluent.kafka.serializers.KafkaAvroSerializer",
            "ai-agent.filtering.stop-words[0]=spam",
            "ai-agent.filtering.excluded-authors[0]=bot-user",
            "ai-agent.filtering.min-length=10",
            "ai-agent.grouping.window-ms=100",
            "ai-agent.summarization.threshold=20",
            "ai-agent.summarization.api-key=test-api-key",
            "ai-agent.summarization.folder-id=test-folder"
        })
@Import(RawLinkUpdateKafkaPipelineIntegrationTest.KafkaTestConfiguration.class)
class RawLinkUpdateKafkaPipelineIntegrationTest {

    private static final String RAW_TOPIC = "link.raw-updates-ai-it";
    private static final String PROCESSED_TOPIC = "link.processed-updates-ai-it";
    private static final String RAW_DLT_TOPIC = RAW_TOPIC + "-dlt";
    private static final KafkaContainer KAFKA = KafkaIntegrationTestEnvironment.KAFKA;

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add(
                "spring.kafka.properties.schema.registry.url",
                RawLinkUpdateKafkaPipelineIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.producer.properties.schema.registry.url",
                RawLinkUpdateKafkaPipelineIntegrationTest::schemaRegistryUrl);
        registry.add(
                "spring.kafka.consumer.properties.schema.registry.url",
                RawLinkUpdateKafkaPipelineIntegrationTest::schemaRegistryUrl);
    }

    @Test
    void consume_whenRawKafkaMessageIsValid_thenPublishesProcessedMessage() throws Exception {
        RawLinkUpdateEvent payload = event(
                "11111111-1111-1111-1111-111111111111", 1L, "Long enough description for summarization", "octocat");

        rawKafkaTemplate().send(RAW_TOPIC, "1", payload).get();

        ConsumerRecord<String, byte[]> record = pollRecordByKey(PROCESSED_TOPIC, "1");
        ProcessedLinkUpdateEvent event = deserializeProcessedAvro(record.value());

        assertThat(record.key()).isEqualTo("1");
        assertThat(event.getEventId()).isEqualTo(payload.getEventId());
        assertThat(event.getId()).isEqualTo(1L);
        assertThat(event.getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(event.getDescription()).isEqualTo("AI summary");
        assertThat(event.getAuthor()).isEqualTo("octocat");
        assertThat(event.getTgChatIds()).containsExactly(10L);
        assertThat(event.getPriority()).isEqualTo("MEDIUM");
    }

    @Test
    void consume_whenDescriptionContainsStopWord_thenDoesNotPublishProcessedMessage() throws Exception {
        rawKafkaTemplate()
                .send(
                        RAW_TOPIC,
                        "filtered-stop-word",
                        event("33333333-3333-3333-3333-333333333333", 3L, "Long enough spam description", "octocat"))
                .get();

        assertNoRecordByKey(PROCESSED_TOPIC, "filtered-stop-word");
    }

    @Test
    void consume_whenAuthorIsExcluded_thenDoesNotPublishProcessedMessage() throws Exception {
        rawKafkaTemplate()
                .send(
                        RAW_TOPIC,
                        "filtered-author",
                        event("44444444-4444-4444-4444-444444444444", 4L, "Long enough description", "bot-user"))
                .get();

        assertNoRecordByKey(PROCESSED_TOPIC, "filtered-author");
    }

    @Test
    void consume_whenAuthorIsBlank_thenDoesNotPublishProcessedMessage() throws Exception {
        rawKafkaTemplate()
                .send(
                        RAW_TOPIC,
                        "filtered-blank-author",
                        event("66666666-6666-6666-6666-666666666666", 6L, "Long enough description", " "))
                .get();

        assertNoRecordByKey(PROCESSED_TOPIC, "filtered-blank-author");
    }

    @Test
    void consume_whenDescriptionIsShorterThanMinimum_thenDoesNotPublishProcessedMessage() throws Exception {
        rawKafkaTemplate()
                .send(
                        RAW_TOPIC,
                        "filtered-short",
                        event("55555555-5555-5555-5555-555555555555", 5L, "short", "octocat"))
                .get();

        assertNoRecordByKey(PROCESSED_TOPIC, "filtered-short");
    }

    @Test
    void consume_whenPayloadIsMalformed_thenSendsMessageDirectlyToDlt() throws Exception {
        byte[] payload = {1, 2, 3, 4};

        byteArrayKafkaTemplate().send(RAW_TOPIC, "malformed", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(RAW_DLT_TOPIC, "malformed");

        assertThat(dltRecord.key()).isEqualTo("malformed");
        assertThat(dltRecord.value()).containsExactly(payload);
    }

    @Test
    void consume_whenSummarizationFails_thenRetriesAndSendsMessageToDlt() throws Exception {
        RawLinkUpdateEvent payload = event(
                "77777777-7777-7777-7777-777777777777", 7L, "Long description that triggers AI failure", "octocat");

        rawKafkaTemplate().send(RAW_TOPIC, "ai-failure", payload).get();

        ConsumerRecord<String, byte[]> dltRecord = pollRecordByKey(RAW_DLT_TOPIC, "ai-failure");

        assertThat(dltRecord.key()).isEqualTo("ai-failure");
        assertThat(dltRecord.value()).isNotEmpty();
        assertNoRecordByKey(PROCESSED_TOPIC, "ai-failure");
    }

    private static KafkaTemplate<String, RawLinkUpdateEvent> rawKafkaTemplate() {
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

    private static void assertNoRecordByKey(String topic, String key) {
        try (KafkaConsumer<String, byte[]> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(topic));

            long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
            while (System.nanoTime() < deadline) {
                var records = consumer.poll(Duration.ofMillis(250));
                for (ConsumerRecord<String, byte[]> record : records) {
                    assertThat(record.key()).isNotEqualTo(key);
                }
            }
        }
    }

    private static KafkaConsumer<String, byte[]> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "raw-link-update-kafka-consumer-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ByteArrayDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private static ProcessedLinkUpdateEvent deserializeProcessedAvro(byte[] payload) {
        try (KafkaAvroDeserializer deserializer = new KafkaAvroDeserializer()) {
            deserializer.configure(
                    Map.of(
                            AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG,
                            schemaRegistryUrl(),
                            KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG,
                            true),
                    false);
            return (ProcessedLinkUpdateEvent) deserializer.deserialize(PROCESSED_TOPIC, payload);
        }
    }

    private static String schemaRegistryUrl() {
        return KafkaIntegrationTestEnvironment.schemaRegistryUrl();
    }

    private static RawLinkUpdateEvent event(String eventId, Long id, String description, String author) {
        return new RawLinkUpdateEvent(
                eventId, id, "https://github.com/user/repo", description, author, List.of(10L));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaTestConfiguration {

        @Bean
        NewTopic rawLinkUpdatesTopic() {
            return new NewTopic(RAW_TOPIC, 1, (short) 1);
        }

        @Bean
        NewTopic processedLinkUpdatesTopic() {
            return new NewTopic(PROCESSED_TOPIC, 1, (short) 1);
        }

        @Bean
        @Primary
        SummarizationClient testSummarizationClient() {
            return description -> {
                if (description.contains("triggers AI failure")) {
                    throw new SummarizationException("AI API unavailable");
                }
                return "AI summary";
            };
        }
    }
}
