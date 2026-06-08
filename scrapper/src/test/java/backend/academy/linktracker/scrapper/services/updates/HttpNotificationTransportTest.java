package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class HttpNotificationTransportTest {

    private final BotClient botClient = Mockito.mock(BotClient.class);
    private final HttpNotificationTransport notificationTransport = new HttpNotificationTransport(botClient);

    @Test
    void send_whenChatIdsAreEmpty_thenReturnsTrueWithoutBotCall() {
        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                UUID.randomUUID(), 1L, "https://github.com/user/repo", "description", null, List.of()));

        assertThat(result).isEqualTo(NotificationDeliveryResult.SKIPPED);
        verify(botClient, never()).sendUpdate(any());
    }

    @Test
    void send_whenPayloadIsValid_thenDelegatesToBotClient() {
        UUID eventId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                eventId, 1L, "https://github.com/user/repo", "description", "octocat", List.of(10L, 20L)));

        assertThat(result).isEqualTo(NotificationDeliveryResult.SENT);
        verify(botClient)
                .sendUpdate(argThat(update -> update.eventId().equals(eventId)
                        && update.id().equals(1L)
                        && update.url().equals("https://github.com/user/repo")
                        && update.description().equals("description")
                        && update.author().equals("octocat")
                        && update.tgChatIds().equals(List.of(10L, 20L))));
    }

    @Test
    void send_whenPayloadIsInvalid_thenReturnsFalse() {
        NotificationDeliveryResult result =
                notificationTransport.send(new UpdateNotification(null, null, "", "", null, List.of(10L)));

        assertThat(result).isEqualTo(NotificationDeliveryResult.INVALID);
        verify(botClient, never()).sendUpdate(any());
    }

    @Test
    void send_whenBotClientFails_thenReturnsFalse() {
        doThrow(new IllegalStateException("boom")).when(botClient).sendUpdate(any(LinkUpdate.class));

        NotificationDeliveryResult result = notificationTransport.send(new UpdateNotification(
                UUID.randomUUID(), 1L, "https://github.com/user/repo", "description", "octocat", List.of(10L)));

        assertThat(result).isEqualTo(NotificationDeliveryResult.FAILED);
        verify(botClient).sendUpdate(any(LinkUpdate.class));
    }
}
