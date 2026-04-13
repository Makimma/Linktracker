package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.DetectedUpdate;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;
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
    private final SchedulerProperties schedulerProperties;
    private final ExecutorService executorService;

    public void process() {
        Long lastSeenId = null;
        List<Link> links;

        do {
            links = linkService.getPageAfterId(schedulerProperties.getBatchSize(), lastSeenId);

            if (!links.isEmpty()) {
                processBatchInParallel(links);
                lastSeenId = links.getLast().getId();
            }
        } while (!links.isEmpty());
    }

    private void processBatchInParallel(List<Link> links) {
        int parallelism = schedulerProperties.getParallelism();
        int chunkSize = Math.ceilDiv(links.size(), parallelism);

        List<Callable<Void>> tasks = new ArrayList<>();

        for (int start = 0; start < links.size(); start += chunkSize) {
            int end = Math.min(start + chunkSize, links.size());
            List<Link> chunk = links.subList(start, end);

            tasks.add(() -> {
                for (Link link : chunk) {
                    try {
                        processLink(link);
                    } catch (Exception ex) {
                        log.atWarn()
                                .addKeyValue("linkId", link.getId())
                                .addKeyValue("url", link.getUrl())
                                .addKeyValue("errorMessage", ex.getMessage())
                                .setCause(ex)
                                .log("Error processing link");
                    }
                }
                return null;
            });
        }

        try {
            executorService.invokeAll(tasks);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.atWarn()
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Batch processing interrupted");
        }
    }

    private void processLink(Link link) {
        var handler = updateHandlers.stream()
                .filter(candidate -> candidate.supports(link.getUrl()))
                .findFirst()
                .orElse(null);

        if (handler == null) {
            return;
        }

        Instant currentUpdatedAt = link.getLastUpdatedAt();
        List<DetectedUpdate> freshUpdates = handler.checkUpdates(link).stream()
                .filter(update -> update.updateTime().isAfter(currentUpdatedAt))
                .sorted(Comparator.comparing(DetectedUpdate::updateTime))
                .toList();

        if (freshUpdates.isEmpty()) {
            return;
        }

        Instant newUpdatedAt =
                freshUpdates.stream().map(DetectedUpdate::updateTime).max(Comparator.naturalOrder()).orElseThrow();
        List<Long> chatIds = loadChatIds(link.getId());
        LinkUpdate update = new LinkUpdate(link.getId(), link.getUrl(), buildDescription(freshUpdates), chatIds);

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

    private String buildDescription(List<DetectedUpdate> updates) {
        return updates.stream().map(this::formatUpdate).collect(Collectors.joining("\n\n"));
    }

    private String formatUpdate(DetectedUpdate update) {
        return """
                Заголовок: %s
                Автор: %s
                Время: %s
                Превью: %s
                """
                .formatted(
                        valueOrDash(update.title()),
                        valueOrDash(update.author()),
                        update.updateTime(),
                        valueOrDash(update.preview()))
                .stripTrailing();
    }

    private String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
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
