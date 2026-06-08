package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import com.example.notification.RawLinkUpdateEvent;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroDeserializerConfig;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class KafkaNotificationTransportIntegrationTest {

    private static final String TOPIC = "link.raw-updates";
    private static final String EMPTY_CHAT_IDS_TOPIC = "link.raw-updates-empty-chat-ids";
    private static final String KAFKA_ALIAS = "kafka";
    private static final String SCHEMA_REGISTRY_ALIAS = "schema-registry";
    private static final int SCHEMA_REGISTRY_PORT = 8081;
    private static final Network NETWORK = Network.newNetwork();

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"))
            .withNetwork(NETWORK)
            .withNetworkAliases(KAFKA_ALIAS)
            .withListener(KAFKA_ALIAS + ":19092");

    @Container
    static final GenericContainer<?> SCHEMA_REGISTRY = new GenericContainer<>(
                    DockerImageName.parse("confluentinc/cp-schema-registry:8.1.0"))
            .withNetwork(NETWORK)
            .withNetworkAliases(SCHEMA_REGISTRY_ALIAS)
            .withExposedPorts(SCHEMA_REGISTRY_PORT)
            .dependsOn(KAFKA)
            .withEnv("SCHEMA_REGISTRY_HOST_NAME", SCHEMA_REGISTRY_ALIAS)
            .withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:" + SCHEMA_REGISTRY_PORT)
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS", "PLAINTEXT://" + KAFKA_ALIAS + ":19092")
            .waitingFor(Wait.forHttp("/subjects").forPort(SCHEMA_REGISTRY_PORT).forStatusCode(200));

    @BeforeAll
    static void createTopic() throws Exception {
        try (AdminClient adminClient = AdminClient.create(Map.of("bootstrap.servers", KAFKA.getBootstrapServers()))) {
            adminClient
                    .createTopics(List.of(
                            new NewTopic(TOPIC, 1, (short) 1), new NewTopic(EMPTY_CHAT_IDS_TOPIC, 1, (short) 1)))
                    .all()
                    .get();
        }
    }

    @Test
    void send_whenPayloadIsValid_thenWritesAvroMessageToKafka() throws Exception {
        KafkaNotificationTransport transport = new KafkaNotificationTransport(kafkaTemplate(), kafkaProperties());
        UpdateNotification notification = new UpdateNotification(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                1L,
                "https://github.com/user/repo",
                "description",
                "octocat",
                List.of(10L, 20L));

        NotificationDeliveryResult result = transport.send(notification);

        assertThat(result).isEqualTo(NotificationDeliveryResult.SENT);

        try (KafkaConsumer<String, byte[]> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            ConsumerRecord<String, byte[]> record = pollSingleRecord(consumer);
            RawLinkUpdateEvent event = deserializeAvro(record.value());

            assertThat(record.key()).isEqualTo("1");
            assertThat(event.getEventId()).isEqualTo(notification.eventId().toString());
            assertThat(event.getId()).isEqualTo(1L);
            assertThat(event.getUrl()).isEqualTo("https://github.com/user/repo");
            assertThat(event.getDescription()).isEqualTo("description");
            assertThat(event.getAuthor()).isEqualTo("octocat");
            assertThat(event.getTgChatIds()).containsExactly(10L, 20L);
        }
    }

    @Test
    void send_whenChatIdsAreEmpty_thenDoesNotWriteMessageToKafka() {
        KafkaNotificationTransport transport =
                new KafkaNotificationTransport(kafkaTemplate(), kafkaProperties(EMPTY_CHAT_IDS_TOPIC));

        NotificationDeliveryResult result = transport.send(new UpdateNotification(
                UUID.randomUUID(), 2L, "https://github.com/user/repo", "description", null, List.of()));

        assertThat(result).isEqualTo(NotificationDeliveryResult.SKIPPED);

        try (KafkaConsumer<String, byte[]> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(EMPTY_CHAT_IDS_TOPIC));

            assertThat(consumer.poll(Duration.ofSeconds(2))).isEmpty();
        }
    }

    private static KafkaTemplate<String, RawLinkUpdateEvent> kafkaTemplate() {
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

    private static KafkaConsumer<String, byte[]> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "kafka-update-sender-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ByteArrayDeserializer.class);
        return new KafkaConsumer<>(properties);
    }

    private static KafkaProperties kafkaProperties() {
        return kafkaProperties(TOPIC);
    }

    private static KafkaProperties kafkaProperties(String topic) {
        KafkaProperties properties = new KafkaProperties();
        properties.setUpdateTopic(topic);
        return properties;
    }

    private static ConsumerRecord<String, byte[]> pollSingleRecord(KafkaConsumer<String, byte[]> consumer) {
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

    private static RawLinkUpdateEvent deserializeAvro(byte[] payload) {
        try (KafkaAvroDeserializer deserializer = new KafkaAvroDeserializer()) {
            deserializer.configure(
                    Map.of(
                            AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG,
                            schemaRegistryUrl(),
                            KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG,
                            true),
                    false);
            return (RawLinkUpdateEvent) deserializer.deserialize(TOPIC, payload);
        }
    }

    private static String schemaRegistryUrl() {
        return "http://" + SCHEMA_REGISTRY.getHost() + ":" + SCHEMA_REGISTRY.getMappedPort(SCHEMA_REGISTRY_PORT);
    }
}
