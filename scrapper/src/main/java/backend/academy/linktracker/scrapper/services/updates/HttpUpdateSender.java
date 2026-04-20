package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class HttpUpdateSender implements UpdateSender {

    private final BotClient botClient;

    @Override
    public boolean send(UpdateNotification notification) {
        if (notification == null || notification.chatIds() == null) {
            return false;
        }

        if (notification.chatIds().isEmpty()) {
            return true;
        }

        LinkUpdate update = new LinkUpdate(
                notification.linkId(), notification.url(), notification.description(), notification.chatIds());

        if (!isValid(update)) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .log("Skip bot notification: invalid update payload");
            return false;
        }

        try {
            botClient.sendUpdate(update);
            return true;
        } catch (Exception ex) {
            log.atWarn()
                    .addKeyValue("linkId", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chatCount", update.tgChatIds().size())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Bot notification failed");
            return false;
        }
    }

    private boolean isValid(LinkUpdate update) {
        return update != null
                && update.id() != null
                && update.id() > 0
                && update.url() != null
                && !update.url().isBlank()
                && update.description() != null
                && !update.description().isBlank()
                && update.tgChatIds() != null
                && !update.tgChatIds().isEmpty();
    }
}
