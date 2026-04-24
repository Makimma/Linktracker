package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class KafkaUpdateSenderIntegrationTest {

    private static final String TOPIC = "link-updates";
    private static final String EMPTY_CHAT_IDS_TOPIC = "link-updates-empty-chat-ids";

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void createTopic() throws Exception {
        try (AdminClient adminClient = AdminClient.create(Map.of(
                "bootstrap.servers", KAFKA.getBootstrapServers()))) {
            adminClient.createTopics(List.of(
                            new NewTopic(TOPIC, 1, (short) 1),
                            new NewTopic(EMPTY_CHAT_IDS_TOPIC, 1, (short) 1)))
                    .all()
                    .get();
        }
    }

    @Test
    void send_whenPayloadIsValid_thenWritesJsonMessageToKafka() throws Exception {
        KafkaUpdateSender sender = new KafkaUpdateSender(kafkaTemplate(), kafkaProperties(), objectMapper);

        boolean sent = sender.send(
                new UpdateNotification(1L, "https://github.com/user/repo", "description", List.of(10L, 20L)));

        assertThat(sent).isTrue();

        try (KafkaConsumer<String, String> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            ConsumerRecord<String, String> record = pollSingleRecord(consumer);

            assertThat(record.key()).isEqualTo("1");
            JsonNode json = objectMapper.readTree(record.value());
            assertThat(json.get("id").asLong()).isEqualTo(1L);
            assertThat(json.get("url").asText()).isEqualTo("https://github.com/user/repo");
            assertThat(json.get("description").asText()).isEqualTo("description");
            assertThat(json.get("tgChatIds").size()).isEqualTo(2);
            assertThat(json.get("tgChatIds").get(0).asLong()).isEqualTo(10L);
            assertThat(json.get("tgChatIds").get(1).asLong()).isEqualTo(20L);
        }
    }

    @Test
    void send_whenChatIdsAreEmpty_thenDoesNotWriteMessageToKafka() {
        KafkaUpdateSender sender =
                new KafkaUpdateSender(kafkaTemplate(), kafkaProperties(EMPTY_CHAT_IDS_TOPIC), objectMapper);

        boolean sent = sender.send(
                new UpdateNotification(2L, "https://github.com/user/repo", "description", List.of()));

        assertThat(sent).isTrue();

        try (KafkaConsumer<String, String> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(EMPTY_CHAT_IDS_TOPIC));

            assertThat(consumer.poll(Duration.ofSeconds(2))).isEmpty();
        }
    }

    private static KafkaTemplate<String, String> kafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.ACKS_CONFIG, "all");
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(properties));
    }

    private static KafkaConsumer<String, String> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "kafka-update-sender-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private static KafkaProperties kafkaProperties() {
        return kafkaProperties(TOPIC);
    }

    private static KafkaProperties kafkaProperties(String topic) {
        KafkaProperties properties = new KafkaProperties();
        properties.setUpdateTopic(topic);
        properties.setDeadLetterTopic("link-updates-dlt");
        return properties;
    }

    private static ConsumerRecord<String, String> pollSingleRecord(KafkaConsumer<String, String> consumer) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            var records = consumer.poll(Duration.ofMillis(250));
            if (!records.isEmpty()) {
                assertThat(records.count()).isEqualTo(1);
                return records.iterator().next();
            }
        }
        throw new AssertionError("Kafka record was not received");
    }
}
