package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.DetectedUpdate;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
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

        List<DetectedUpdate> updates = handler.checkUpdates(link);
        Instant newUpdatedAt = updates.stream()
                .map(DetectedUpdate::updateTime)
                .max(Comparator.naturalOrder())
                .orElse(null);
        Instant currentUpdatedAt = link.getLastUpdatedAt();

        boolean hasUpdate = newUpdatedAt != null && newUpdatedAt.isAfter(currentUpdatedAt);
        if (hasUpdate) {
            var chatIds = loadChatIds(link.getId());
            LinkUpdate update = new LinkUpdate(link.getId(), link.getUrl(), "Здесь описание обновления", chatIds);

            if (!chatIds.isEmpty() && !isValid(update)) {
                log.atWarn()
                        .addKeyValue("linkId", update.id())
                        .addKeyValue("url", update.url())
                        .addKeyValue("chatCount", update.tgChatIds().size())
                        .log("Skip bot notification: invalid update payload");
                return;
            }

            link.setLastUpdatedAt(newUpdatedAt);
            linkService.save(link);

            if (chatIds.isEmpty()) {
                return;
            }

            try {
                botClient.sendUpdate(update);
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

    private List<Long> loadChatIds(Long linkId) {
        List<Long> chatIds = new ArrayList<>();
        Long lastSeenSubscriptionId = null;
        List<Subscription> subscriptions;

        do {
            subscriptions =
                    subscriptionService.getSubscriptionsByLinkIdAfterId(linkId, PAGE_SIZE, lastSeenSubscriptionId);
            chatIds.addAll(subscriptions.stream()
                    .map(Subscription::getTelegramChat)
                    .map(TelegramChat::getChatId)
                    .toList());

            if (!subscriptions.isEmpty()) {
                lastSeenSubscriptionId = subscriptions.getLast().getId();
            }
        } while (!subscriptions.isEmpty());

        return chatIds;
    }
}
