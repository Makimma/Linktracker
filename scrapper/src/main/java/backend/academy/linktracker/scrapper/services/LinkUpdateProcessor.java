package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkUpdateProcessor {

    private static final int PAGE_SIZE = 500;

    private final BotClient botClient;
    private final LinkService linkService;
    private final List<LinkUpdateHandler> updateHandlers;
    private final SubscriptionService subscriptionService;

    public void process() {
        Long lastSeenId = null;
        List<Link> links;

        do {
            links = linkService.getPageAfterId(PAGE_SIZE, lastSeenId);

            for (Link link : links) {
                processLink(link);
                lastSeenId = link.getId();
            }
        } while (!links.isEmpty());
    }

    private void processLink(Link link) {
        var handler = updateHandlers.stream()
                .filter(candidate -> candidate.supports(link.getUrl()))
                .findFirst()
                .orElse(null);

        if (handler == null) {
            return;
        }

        Instant newUpdatedAt = handler.checkUpdate(link.getUrl()).orElse(null);
        Instant currentUpdatedAt = link.getLastUpdatedAt();

        boolean hasUpdate = newUpdatedAt != null && newUpdatedAt.isAfter(currentUpdatedAt);
        if (hasUpdate) {
            var subscriptions = subscriptionService.getSubscriptionsByLinkId(link.getId());
            var chatIds = subscriptions.stream()
                    .map(Subscription::getTelegramChat)
                    .map(TelegramChat::getChatId)
                    .toList();
            LinkUpdate update = new LinkUpdate(link.getId(), link.getUrl(), "Здесь описание обновления", chatIds);

            if (!chatIds.isEmpty() && !isValid(update)) {
                log.atWarn()
                        .addKeyValue("linkId", update.id())
                        .addKeyValue("url", update.url())
                        .addKeyValue("chatCount", update.tgChatIds().size())
                        .log("Skip bot notification: invalid update payload");
                return;
            }

            boolean notificationSent = chatIds.isEmpty();

            if (!chatIds.isEmpty()) {
                try {
                    botClient.sendUpdate(update);
                    notificationSent = true;
                } catch (Exception ex) {
                    log.atWarn()
                            .addKeyValue("linkId", update.id())
                            .addKeyValue("url", update.url())
                            .addKeyValue("chatCount", update.tgChatIds().size())
                            .addKeyValue("errorMessage", ex.getMessage())
                            .setCause(ex)
                            .log("Bot notification failed");
                }
            }

            if (notificationSent) {
                link.setLastUpdatedAt(newUpdatedAt);
                linkService.save(link);
            }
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
