package backend.academy.linktracker.scrapper.mappers;

import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.experimental.UtilityClass;

@UtilityClass
public class LinkUpdateMapper {

    public static LinkUpdate toLinkUpdate(UpdateNotification notification) {
        return new LinkUpdate(
                notification.eventId(),
                notification.linkId(),
                notification.url(),
                notification.description(),
                notification.author(),
                notification.chatIds());
    }

    public static boolean isValid(LinkUpdate update) {
        return update != null
                && update.eventId() != null
                && update.id() != null
                && update.id() > 0
                && update.url() != null
                && !update.url().isBlank()
                && update.description() != null
                && !update.description().isBlank()
                && update.author() != null
                && !update.author().isBlank()
                && update.tgChatIds() != null
                && !update.tgChatIds().isEmpty();
    }
}
