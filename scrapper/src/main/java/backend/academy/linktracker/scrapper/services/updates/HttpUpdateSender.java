package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import static backend.academy.linktracker.scrapper.mappers.LinkUpdateMapper.isValid;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.notifications", name = "transport", havingValue = "http")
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

        LinkUpdate update = LinkUpdateMapper.toLinkUpdate(notification);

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
}
