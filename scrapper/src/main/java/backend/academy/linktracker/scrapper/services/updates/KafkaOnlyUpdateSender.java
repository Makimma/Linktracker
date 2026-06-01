package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.notifications", name = "transport", havingValue = "kafka", matchIfMissing = true)
public class KafkaOnlyUpdateSender implements UpdateSender {

    private final KafkaNotificationTransport kafkaNotificationTransport;

    @Override
    public boolean send(UpdateNotification notification) {
        NotificationDeliveryResult result = kafkaNotificationTransport.send(notification);
        return result == NotificationDeliveryResult.SENT || result == NotificationDeliveryResult.SKIPPED;
    }
}
