package backend.academy.linktracker.bot.exceptions;

import java.util.List;
import java.util.UUID;

public class NotificationDeliveryException extends RuntimeException {

    public NotificationDeliveryException(UUID eventId, List<Long> failedChatIds) {
        super("Failed to deliver notification %s to chats %s".formatted(eventId, failedChatIds));
    }
}
