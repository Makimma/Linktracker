package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.entities.BotNotificationDelivery;
import backend.academy.linktracker.bot.properties.NotificationDeliveryProperties;
import backend.academy.linktracker.bot.repository.BotNotificationDeliveryRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BotNotificationDeliveryService {

    private final BotNotificationDeliveryRepository deliveryRepository;
    private final NotificationDeliveryProperties deliveryProperties;
    private final Clock clock;

    @Transactional
    public void createPendingDeliveries(UUID eventId, List<Long> chatIds) {
        deliveryRepository.createPendingDeliveries(eventId, chatIds, clock.instant());
    }

    @Transactional
    public List<BotNotificationDelivery> claimDeliveries(UUID eventId, List<Long> chatIds) {
        Instant now = clock.instant();
        return deliveryRepository.claimDeliveries(eventId, chatIds, now, now.plus(deliveryProperties.getLockTtl()));
    }

    @Transactional
    public void markSent(UUID eventId, Long chatId) {
        deliveryRepository.markSent(eventId, chatId, clock.instant());
    }

    @Transactional
    public void markFailed(UUID eventId, Long chatId, String error) {
        deliveryRepository.markFailed(eventId, chatId, error, clock.instant());
    }
}
