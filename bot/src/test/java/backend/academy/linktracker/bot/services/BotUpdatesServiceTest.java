package backend.academy.linktracker.bot.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.entities.BotNotificationDelivery;
import backend.academy.linktracker.bot.entities.BotNotificationDeliveryStatus;
import backend.academy.linktracker.bot.exceptions.NotificationDeliveryException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class BotUpdatesServiceTest {

    private static final UUID EVENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    private static final Duration LOCK_TTL = Duration.ofMinutes(1);

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final BotNotificationDeliveryService deliveryService = Mockito.mock(BotNotificationDeliveryService.class);
    private final BotUpdatesService botUpdatesService = new BotUpdatesService(telegramClient, deliveryService);

    @Test
    void sendMessages_whenMultipleChatIdsProvided_thenSendMessageToClaimedChats() {
        String url = "https://example.com";
        String description = "updated";
        String message = "Обновление: https://example.com updated";
        List<Long> tgChatIds = List.of(1L, 2L, 3L);

        when(deliveryService.claimDeliveries(EVENT_ID, tgChatIds))
                .thenReturn(List.of(delivery(1L), delivery(2L), delivery(3L)));

        botUpdatesService.sendMessages(EVENT_ID, 1L, url, description, tgChatIds);

        verify(deliveryService).createPendingDeliveries(EVENT_ID, tgChatIds);
        verify(deliveryService).claimDeliveries(EVENT_ID, tgChatIds);
        verify(telegramClient).sendMessage(1L, message);
        verify(telegramClient).sendMessage(2L, message);
        verify(telegramClient).sendMessage(3L, message);
        verify(deliveryService).markSent(EVENT_ID, 1L);
        verify(deliveryService).markSent(EVENT_ID, 2L);
        verify(deliveryService).markSent(EVENT_ID, 3L);
        verifyNoMoreInteractions(telegramClient);
    }

    @Test
    void sendMessages_whenDuplicateEventIsAlreadySent_thenDoesNotSendTelegramMessages() {
        List<Long> tgChatIds = List.of(1L, 2L);
        when(deliveryService.claimDeliveries(EVENT_ID, tgChatIds)).thenReturn(List.of());

        botUpdatesService.sendMessages(EVENT_ID, 1L, "https://example.com", "updated", tgChatIds);

        verify(deliveryService).createPendingDeliveries(EVENT_ID, tgChatIds);
        verify(deliveryService).claimDeliveries(EVENT_ID, tgChatIds);
        verify(telegramClient, never()).sendMessage(Mockito.anyLong(), Mockito.anyString());
    }

    @Test
    void sendMessages_whenOneChatFails_thenMarksFailureAndThrowsAfterProcessingClaimedChats() {
        String message = "Обновление: https://example.com updated";
        List<Long> tgChatIds = List.of(1L, 2L);
        IllegalStateException cause = new IllegalStateException("telegram is unavailable");
        when(deliveryService.claimDeliveries(EVENT_ID, tgChatIds)).thenReturn(List.of(delivery(1L), delivery(2L)));
        doThrow(cause).when(telegramClient).sendMessage(2L, message);

        assertThatThrownBy(
                        () -> botUpdatesService.sendMessages(EVENT_ID, 1L, "https://example.com", "updated", tgChatIds))
                .isInstanceOf(NotificationDeliveryException.class)
                .hasMessageContaining(EVENT_ID.toString())
                .hasMessageContaining("2");

        verify(telegramClient).sendMessage(1L, message);
        verify(telegramClient).sendMessage(2L, message);
        verify(deliveryService).markSent(EVENT_ID, 1L);
        verify(deliveryService).markFailed(EVENT_ID, 2L, "telegram is unavailable");
    }

    private static BotNotificationDelivery delivery(Long chatId) {
        return new BotNotificationDelivery(
                EVENT_ID,
                chatId,
                BotNotificationDeliveryStatus.PROCESSING,
                1,
                NOW.plus(LOCK_TTL),
                NOW,
                NOW,
                null,
                null);
    }
}
