package backend.academy.linktracker.scrapper.services.updates;

import static backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper.isValid;

import backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.extern.slf4j.Slf4j;

@Slf4j
abstract class ValidatingNotificationTransport implements NotificationTransport {

    @Override
    public final NotificationDeliveryResult send(UpdateNotification notification) {
        if (notification == null || notification.chatIds() == null) {
            return NotificationDeliveryResult.INVALID;
        }

        if (notification.chatIds().isEmpty()) {
            return NotificationDeliveryResult.SKIPPED;
        }

        LinkUpdate update = LinkUpdateMapper.toLinkUpdate(notification);

        if (!isValid(update)) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .log("Skip bot notification: invalid update payload");
            return NotificationDeliveryResult.INVALID;
        }

        return sendValid(update);
    }

    protected abstract NotificationDeliveryResult sendValid(LinkUpdate update);
}
