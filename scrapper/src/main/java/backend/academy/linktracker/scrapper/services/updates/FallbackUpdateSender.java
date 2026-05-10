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
            if (httpNotificationTransport.send(notification)) {
                return true;
            }
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("HTTP notification transport failed with exception; falling back to Kafka");
            return kafkaNotificationTransport.send(notification);
        }

        log.atWarn().log("HTTP notification transport failed; falling back to Kafka");
        return kafkaNotificationTransport.send(notification);
    }
}
