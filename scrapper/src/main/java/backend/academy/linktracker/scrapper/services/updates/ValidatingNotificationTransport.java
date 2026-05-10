package backend.academy.linktracker.scrapper.services.updates;

import static backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper.isValid;

import backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.extern.slf4j.Slf4j;

@Slf4j
abstract class ValidatingNotificationTransport implements NotificationTransport {

    @Override
    public final boolean send(UpdateNotification notification) {
        if (notification == null || notification.chatIds() == null) {
            return false;
        }

        if (notification.chatIds().isEmpty()) {
            return true;
        }

        LinkUpdate update = LinkUpdateMapper.toLinkUpdate(notification);

        if (!isValid(update)) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .log("Skip bot notification: invalid update payload");
            return false;
        }

        return sendValid(update);
    }

    protected abstract boolean sendValid(LinkUpdate update);
}
