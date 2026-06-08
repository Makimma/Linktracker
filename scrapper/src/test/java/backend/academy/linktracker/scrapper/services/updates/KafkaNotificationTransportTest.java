package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import com.example.notification.RawLinkUpdateEvent;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

public class KafkaNotificationTransportTest {

    private final KafkaTemplate<String, RawLinkUpdateEvent> kafkaTemplate = Mockito.mock(KafkaTemplate.class);
    private final KafkaProperties kafkaProperties = kafkaProperties();

    private final KafkaNotificationTransport notificationTransport =
            new KafkaNotificationTransport(kafkaTemplate, kafkaProperties);

    private static KafkaProperties kafkaProperties() {
        KafkaProperties properties = new KafkaProperties();
        properties.setUpdateTopic("link.raw-updates");
        return properties;
    }

    @SuppressWarnings("unchecked")
    private static SendResult<String, RawLinkUpdateEvent> sendResult() {
        return Mockito.mock(SendResult.class);
    }

    @Test
    void send_whenPayloadIsValid_thenSendsAvroEventToKafka() throws Exception {
        when(kafkaTemplate.send(anyString(), anyString(), any(RawLinkUpdateEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(sendResult()));

        UUID eventId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UpdateNotification notification = new UpdateNotification(
                eventId, 1L, "https://github.com/user/repo", "description", "octocat", List.of(10L, 20L));

        NotificationDeliveryResult result = notificationTransport.send(notification);

        assertThat(result).isEqualTo(NotificationDeliveryResult.SENT);

        ArgumentCaptor<RawLinkUpdateEvent> eventCaptor = ArgumentCaptor.forClass(RawLinkUpdateEvent.class);
        verify(kafkaTemplate).send(eq("link.raw-updates"), eq("1"), eventCaptor.capture());

        RawLinkUpdateEvent event = eventCaptor.getValue();
        assertThat(event.getEventId()).isEqualTo(eventId.toString());
        assertThat(event.getId()).isEqualTo(1L);
        assertThat(event.getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(event.getDescription()).isEqualTo("description");
        assertThat(event.getAuthor()).isEqualTo("octocat");
        assertThat(event.getTgChatIds()).containsExactly(10L, 20L);
    }

    @Test
    void send_whenChatIdsAreEmpty_thenReturnsTrueWithoutKafkaCall() {
        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                UUID.randomUUID(), 1L, "https://github.com/user/repo", "description", null, List.of()));

        assertThat(result).isEqualTo(NotificationDeliveryResult.SKIPPED);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any(RawLinkUpdateEvent.class));
    }

    @Test
    void send_whenPayloadIsInvalid_thenReturnsFalseWithoutKafkaCall() {
        NotificationDeliveryResult result =
                notificationTransport.send(new UpdateNotification(null, null, "", "", null, List.of(10L)));

        assertThat(result).isEqualTo(NotificationDeliveryResult.INVALID);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any(RawLinkUpdateEvent.class));
    }

    @Test
    void send_whenNotificationIsNull_thenReturnsFalseWithoutKafkaCall() {
        NotificationDeliveryResult result = notificationTransport.send(null);

        assertThat(result).isEqualTo(NotificationDeliveryResult.INVALID);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any(RawLinkUpdateEvent.class));
    }

    @Test
    void send_whenChatIdsAreNull_thenReturnsFalseWithoutKafkaCall() {
        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                UUID.randomUUID(), 1L, "https://github.com/user/repo", "description", null, null));

        assertThat(result).isEqualTo(NotificationDeliveryResult.INVALID);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any(RawLinkUpdateEvent.class));
    }

    @Test
    void send_whenKafkaFails_thenReturnsFalse() {
        CompletableFuture<SendResult<String, RawLinkUpdateEvent>> future = new CompletableFuture<>();
        future.completeExceptionally(new IllegalStateException("boom"));

        when(kafkaTemplate.send(anyString(), anyString(), any(RawLinkUpdateEvent.class)))
                .thenReturn(future);

        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                UUID.randomUUID(), 1L, "https://github.com/user/repo", "description", "octocat", List.of(10L)));

        assertThat(result).isEqualTo(NotificationDeliveryResult.FAILED);
        verify(kafkaTemplate).send(eq("link.raw-updates"), eq("1"), any(RawLinkUpdateEvent.class));
    }
}
