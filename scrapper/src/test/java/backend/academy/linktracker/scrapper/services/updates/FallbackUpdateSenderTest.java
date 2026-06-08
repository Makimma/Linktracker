package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class FallbackUpdateSenderTest {

    private final HttpNotificationTransport httpNotificationTransport = Mockito.mock(HttpNotificationTransport.class);
    private final KafkaNotificationTransport kafkaNotificationTransport =
            Mockito.mock(KafkaNotificationTransport.class);
    private final FallbackUpdateSender fallbackUpdateSender =
            new FallbackUpdateSender(httpNotificationTransport, kafkaNotificationTransport);

    @Test
    void send_whenHttpSucceeds_thenDoesNotUseKafka() {
        UpdateNotification notification = notification();
        when(httpNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.SENT);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isTrue();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport, never()).send(notification);
    }

    @Test
    void send_whenHttpFailsAndKafkaSucceeds_thenReturnsTrue() {
        UpdateNotification notification = notification();
        when(httpNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.FAILED);
        when(kafkaNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.SENT);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isTrue();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport).send(notification);
    }

    @Test
    void send_whenHttpThrowsAndKafkaSucceeds_thenReturnsTrue() {
        UpdateNotification notification = notification();
        when(httpNotificationTransport.send(notification)).thenThrow(new IllegalStateException("http unavailable"));
        when(kafkaNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.SENT);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isTrue();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport).send(notification);
    }

    @Test
    void send_whenBothTransportsFail_thenReturnsFalse() {
        UpdateNotification notification = notification();
        when(httpNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.FAILED);
        when(kafkaNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.FAILED);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isFalse();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport).send(notification);
    }

    @Test
    void send_whenHttpResultIsInvalid_thenDoesNotUseKafka() {
        UpdateNotification notification = new UpdateNotification(null, null, "", "", null, List.of(1L));
        when(httpNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.INVALID);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isFalse();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport, never()).send(notification);
    }

    @Test
    void send_whenHttpResultIsSkipped_thenReturnsTrueWithoutKafka() {
        UpdateNotification notification =
                new UpdateNotification(UUID.randomUUID(), 10L, "https://example.com", "updated", null, List.of());
        when(httpNotificationTransport.send(notification)).thenReturn(NotificationDeliveryResult.SKIPPED);

        boolean sent = fallbackUpdateSender.send(notification);

        assertThat(sent).isTrue();
        verify(httpNotificationTransport).send(notification);
        verify(kafkaNotificationTransport, never()).send(notification);
    }

    private UpdateNotification notification() {
        return new UpdateNotification(
                UUID.randomUUID(), 10L, "https://example.com", "updated", "octocat", List.of(1L, 2L));
    }
}
