package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.notifications", name = "transport", havingValue = "fallback")
public class FallbackUpdateSender implements UpdateSender {

    private final HttpNotificationTransport httpNotificationTransport;
    private final KafkaNotificationTransport kafkaNotificationTransport;

    @Override
    public boolean send(UpdateNotification notification) {
        try {
            NotificationDeliveryResult httpResult = httpNotificationTransport.send(notification);
            return switch (httpResult) {
                case SENT, SKIPPED -> true;
                case INVALID -> false;
                case FAILED -> sendViaKafka(notification);
            };
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("HTTP notification transport failed with exception; falling back to Kafka");
            return sendViaKafka(notification);
        }
    }

    private boolean sendViaKafka(UpdateNotification notification) {
        log.atWarn().log("HTTP notification transport failed; falling back to Kafka");
        NotificationDeliveryResult kafkaResult = kafkaNotificationTransport.send(notification);
        return kafkaResult == NotificationDeliveryResult.SENT || kafkaResult == NotificationDeliveryResult.SKIPPED;
    }
}
