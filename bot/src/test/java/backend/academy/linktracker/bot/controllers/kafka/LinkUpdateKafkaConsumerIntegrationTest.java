package backend.academy.linktracker.bot.controllers.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest(
        classes = BotApplication.class,
        properties  = {
            "app.kafka.update-topic=link-updates-it",
            "app.kafka.dead-letter-topic=link-updates-it-dlt",
            "app.kafka.max-attempts=3",
            "app.kafka.retry-backoff-ms=100",
            "app.kafka.retry-topic.auto-create=true",
            "app.kafka.retry-topic.partitions=1",
            "app.kafka.retry-topic.replication-factor=1",
            "spring.kafka.consumer.auto-offset-reset=earliest"
        })
@Import(LinkUpdateKafkaConsumerIntegrationTest.KafkaTestConfiguration.class)
class LinkUpdateKafkaConsumerIntegrationTest {

    private static final String TOPIC = "link-updates-it";
    private static final String DLT_TOPIC = TOPIC + "-dlt";

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @MockitoBean
    BotUpdatesService botUpdatesService;

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @BeforeEach
    void resetMocks() {
        reset(botUpdatesService);
    }

    @Test
    void consume_whenKafkaMessageIsValid_thenDelegatesToBotUpdatesService() throws Exception {
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplate();

        kafkaTemplate.send(TOPIC, "1", """
                {
                  "id": 1,
                  "url": "https://example.com",
                  "description": "updated",
                  "tgChatIds": [10, 20]
                }
                """).get();

        verify(botUpdatesService, timeout(10_000))
                .sendMessages(1L, "https://example.com", "updated", List.of(10L, 20L));
    }

    @Test
    void consume_whenSeveralKafkaMessagesAreValid_thenDelegatesEachMessage() throws Exception {
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplate();

        kafkaTemplate.send(TOPIC, "2", """
                {
                  "id": 2,
                  "url": "https://example.com/first",
                  "description": "first update",
                  "tgChatIds": [10]
                }
                """).get();
        kafkaTemplate.send(TOPIC, "3", """
                {
                  "id": 3,
                  "url": "https://example.com/second",
                  "description": "second update",
                  "tgChatIds": [20, 30]
                }
                """).get();

        verify(botUpdatesService, timeout(10_000))
                .sendMessages(2L, "https://example.com/first", "first update", List.of(10L));
        verify(botUpdatesService, timeout(10_000))
                .sendMessages(3L, "https://example.com/second", "second update", List.of(20L, 30L));
    }

    @Test
    void consume_whenPayloadIsMalformed_thenSendsMessageDirectlyToDlt() throws Exception {
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplate();

        kafkaTemplate.send(TOPIC, "malformed", "{ \"id\": 1, \"url\": }").get();

        ConsumerRecord<String, String> dltRecord = pollRecordByKey(DLT_TOPIC, "malformed");

        assertThat(dltRecord.key()).isEqualTo("malformed");
        assertThat(dltRecord.value()).isEqualTo("{ \"id\": 1, \"url\": }");
        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenPayloadIsInvalid_thenSendsMessageDirectlyToDlt() throws Exception {
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplate();
        String payload = """
                {
                  "id": 0,
                  "url": "example.com",
                  "description": "",
                  "tgChatIds": []
                }
                """;

        kafkaTemplate.send(TOPIC, "invalid", payload).get();

        ConsumerRecord<String, String> dltRecord = pollRecordByKey(DLT_TOPIC, "invalid");

        assertThat(dltRecord.key()).isEqualTo("invalid");
        assertThat(dltRecord.value()).isEqualTo(payload);
        verifyNoInteractions(botUpdatesService);
    }

    @Test
    void consume_whenBotUpdatesServiceFails_thenRetriesAndSendsMessageToDlt() throws Exception {
        KafkaTemplate<String, String> kafkaTemplate = kafkaTemplate();
        String payload = """
                {
                  "id": 4,
                  "url": "https://example.com/retry",
                  "description": "retry update",
                  "tgChatIds": [40]
                }
                """;
        doThrow(new IllegalStateException("telegram is unavailable"))
                .when(botUpdatesService)
                .sendMessages(4L, "https://example.com/retry", "retry update", List.of(40L));

        kafkaTemplate.send(TOPIC, "retry", payload).get();

        ConsumerRecord<String, String> dltRecord = pollRecordByKey(DLT_TOPIC, "retry");

        assertThat(dltRecord.key()).isEqualTo("retry");
        assertThat(dltRecord.value()).isEqualTo(payload);
        verify(botUpdatesService, timeout(10_000).times(3))
                .sendMessages(4L, "https://example.com/retry", "retry update", List.of(40L));
    }

    private static KafkaTemplate<String, String> kafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.ACKS_CONFIG, "all");
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(properties));
    }

    private static ConsumerRecord<String, String> pollRecordByKey(String topic, String key) {
        try (KafkaConsumer<String, String> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(topic));

            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (System.nanoTime() < deadline) {
                var records = consumer.poll(Duration.ofMillis(250));
                for (ConsumerRecord<String, String> record : records) {
                    if (key.equals(record.key())) {
                        return record;
                    }
                }
            }
        }

        throw new AssertionError("Kafka record with key " + key + " was not received from topic " + topic);
    }

    private static KafkaConsumer<String, String> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "link-update-kafka-consumer-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaTestConfiguration {

        @Bean
        NewTopic linkUpdatesTopic() {
            return new NewTopic(TOPIC, 1, (short) 1);
        }
    }
}
