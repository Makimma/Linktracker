package backend.academy.linktracker.bot.controllers.kafka;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.reset;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.services.BotUpdatesService;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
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
            "app.kafka.dead-letter-topic=link-updates-dlt-it",
            "spring.kafka.consumer.auto-offset-reset=earliest"
        })
@Import(LinkUpdateKafkaConsumerIntegrationTest.KafkaTestConfiguration.class)
class LinkUpdateKafkaConsumerIntegrationTest {

    private static final String TOPIC = "link-updates-it";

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

    private static KafkaTemplate<String, String> kafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.ACKS_CONFIG, "all");
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(properties));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaTestConfiguration {

        @Bean
        NewTopic linkUpdatesTopic() {
            return new NewTopic(TOPIC, 1, (short) 1);
        }
    }
}
