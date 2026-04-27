package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.entities.BotNotificationDelivery;
import backend.academy.linktracker.bot.exceptions.NotificationDeliveryException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class BotUpdatesService {

    private final TelegramClient telegramClient;
    private final BotNotificationDeliveryService deliveryService;

    public void sendMessages(UUID eventId, Long id, String url, String description, List<Long> tgChatIds) {
        deliveryService.createPendingDeliveries(eventId, tgChatIds);
        List<BotNotificationDelivery> deliveries = deliveryService.claimDeliveries(eventId, tgChatIds);
        List<Long> failedChatIds = new ArrayList<>();

        for (BotNotificationDelivery delivery : deliveries) {
            try {
                telegramClient.sendMessage(delivery.getChatId(), "Обновление: " + url + " " + description);
                deliveryService.markSent(eventId, delivery.getChatId());
            } catch (RuntimeException ex) {
                failedChatIds.add(delivery.getChatId());
                deliveryService.markFailed(eventId, delivery.getChatId(), ex.getMessage());
                log.atWarn()
                        .addKeyValue("eventId", eventId)
                        .addKeyValue("updateId", id)
                        .addKeyValue("chatId", delivery.getChatId())
                        .setCause(ex)
                        .log("Failed to send Telegram update notification");
            }
        }

        if (!failedChatIds.isEmpty()) {
            throw new NotificationDeliveryException(eventId, failedChatIds);
        }
    }
}
