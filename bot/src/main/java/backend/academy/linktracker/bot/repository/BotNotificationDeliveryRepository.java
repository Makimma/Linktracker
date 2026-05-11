package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.entities.BotNotificationDelivery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BotNotificationDeliveryRepository {

    void createPendingDeliveries(UUID eventId, List<Long> chatIds, Instant now);

    List<BotNotificationDelivery> claimDeliveries(UUID eventId, List<Long> chatIds, Instant now, Instant lockedUntil);

    void markSent(UUID eventId, Long chatId, Instant sentAt);

    void markFailed(UUID eventId, Long chatId, String error, Instant updatedAt);
}
