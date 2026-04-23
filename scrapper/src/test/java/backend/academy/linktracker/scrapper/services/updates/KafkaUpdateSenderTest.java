package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

public class KafkaUpdateSenderTest {

    private final KafkaTemplate<String, String> kafkaTemplate = Mockito.mock(KafkaTemplate.class);
    private final KafkaProperties kafkaProperties = kafkaProperties();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final KafkaUpdateSender updateSender = new KafkaUpdateSender(kafkaTemplate, kafkaProperties, objectMapper);

    private static KafkaProperties kafkaProperties() {
        KafkaProperties properties = new KafkaProperties();
        properties.setUpdateTopic("link-updates");
        properties.setDeadLetterTopic("link-updates-dlt");
        return properties;
    }

    @SuppressWarnings("unchecked")
    private static SendResult<String, String> sendResult() {
        return Mockito.mock(SendResult.class);
    }

    @Test
    void send_whenPayloadIsValid_thenSendsJsonToKafka() throws Exception {
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(sendResult()));

        UpdateNotification notification =
                new UpdateNotification(1L, "https://github.com/user/repo", "description", List.of(10L, 20L));

        boolean sent = updateSender.send(notification);

        assertThat(sent).isTrue();

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("link-updates"), eq("1"), payloadCaptor.capture());

        JsonNode json = objectMapper.readTree(payloadCaptor.getValue());
        assertThat(json.get("id").asLong()).isEqualTo(1L);
        assertThat(json.get("url").asText()).isEqualTo("https://github.com/user/repo");
        assertThat(json.get("description").asText()).isEqualTo("description");
        assertThat(json.get("tgChatIds").size()).isEqualTo(2);
        assertThat(json.get("tgChatIds").get(0).asLong()).isEqualTo(10L);
        assertThat(json.get("tgChatIds").get(1).asLong()).isEqualTo(20L);
    }

    @Test
    void send_whenChatIdsAreEmpty_thenReturnsTrueWithoutKafkaCall() {
        boolean sent =
                updateSender.send(new UpdateNotification(1L, "https://github.com/user/repo", "description", List.of()));

        assertThat(sent).isTrue();
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void send_whenPayloadIsInvalid_thenReturnsFalseWithoutKafkaCall() {
        boolean sent = updateSender.send(new UpdateNotification(null, "", "", List.of(10L)));

        assertThat(sent).isFalse();
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void send_whenNotificationIsNull_thenReturnsFalseWithoutKafkaCall() {
        boolean sent = updateSender.send(null);

        assertThat(sent).isFalse();
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void send_whenChatIdsAreNull_thenReturnsFalseWithoutKafkaCall() {
        boolean sent = updateSender.send(new UpdateNotification(1L, "https://github.com/user/repo", "description", null));

        assertThat(sent).isFalse();
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void send_whenKafkaFails_thenReturnsFalse() {
        CompletableFuture<SendResult<String, String>> future = new CompletableFuture<>();
        future.completeExceptionally(new IllegalStateException("boom"));

        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(future);

        boolean sent =
                updateSender.send(new UpdateNotification(1L, "https://github.com/user/repo", "description", List.of(10L)));

        assertThat(sent).isFalse();
        verify(kafkaTemplate).send(eq("link-updates"), eq("1"), anyString());
    }
}
