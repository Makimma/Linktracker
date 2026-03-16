package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.clients.bot.BotRestClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class LinkUpdateProcessor {

    private final BotRestClient botRestClient;
    //    private final BotGrpcClient botClient;
    private final LinkService linkService;
    private final List<LinkUpdateHandler> updateHandlers;
    private final SubscriptionService subscriptionService;

    public void process() {
        List<Link> links = linkService.getAll();

        for (var link : links) {
            var handler = updateHandlers.stream()
                    .filter(candidate -> candidate.supports(link.getUrl()))
                    .findFirst()
                    .orElse(null);

            if (handler == null) {
                continue;
            }

            Instant newUpdatedAt = handler.checkUpdate(link.getUrl()).orElse(null);
            Instant currentUpdatedAt = link.getLastUpdatedAt();
            boolean hasUpdate =
                    newUpdatedAt != null && (currentUpdatedAt == null || newUpdatedAt.isAfter(currentUpdatedAt));

            if (hasUpdate) {
                var subscriptions = subscriptionService.getSubscriptionsByLinkId(link.getId());
                var chatIds = subscriptions.stream()
                        .map(Subscription::getKey)
                        .map(SubscriptionKey::chatId)
                        .toList();

                boolean notificationSent = chatIds.isEmpty()
                        || botRestClient.sendUpdate(
                                new LinkUpdate(link.getId(), link.getUrl(), "Здесь описание обновления", chatIds));

                if (notificationSent) {
                    link.setLastUpdatedAt(newUpdatedAt);
                    linkService.save(link);
                }
            }
        }
    }
}
