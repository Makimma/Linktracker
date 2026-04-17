package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.DetectedUpdate;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.services.LinkService;
import backend.academy.linktracker.scrapper.services.SubscriptionService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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

    private final LinkService linkService;
    private final List<LinkUpdateHandler> updateHandlers;
    private final SubscriptionService subscriptionService;
    private final SchedulerProperties schedulerProperties;
    private final ExecutorService executorService;
    private final UpdateSender updateSender;

    public void process() {
        Long lastSeenId = null;
        List<Link> links;

        do {
            if (Thread.currentThread().isInterrupted()) {
                return;
            }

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

                        notifyLinkProcessingFailure(link, ex.getMessage());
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

        Instant newUpdatedAt = freshUpdates.stream()
                .map(DetectedUpdate::updateTime)
                .max(Comparator.naturalOrder())
                .orElseThrow();
        List<Long> chatIds = loadChatIds(link.getId());
        UpdateNotification notification =
                new UpdateNotification(link.getId(), link.getUrl(), buildDescription(freshUpdates), chatIds);

        if (!chatIds.isEmpty() && !isValid(notification)) {
            log.atWarn()
                    .addKeyValue("linkId", notification.linkId())
                    .addKeyValue("url", notification.url())
                    .addKeyValue("chatCount", notification.chatIds().size())
                    .log("Skip bot notification: invalid update payload");
            return;
        }

        if (chatIds.isEmpty()) {
            link.setLastUpdatedAt(newUpdatedAt);
            linkService.save(link);
            return;
        }

        if (!updateSender.send(notification)) {
            return;
        }

        link.setLastUpdatedAt(newUpdatedAt);
        linkService.save(link);
    }

    private String buildDescription(List<DetectedUpdate> updates) {
        return updates.stream().map(this::formatUpdate).collect(Collectors.joining("\n\n"));
    }

    private String formatUpdate(DetectedUpdate update) {
        return ("Заголовок: %s%n" + "Автор: %s%n" + "Время: %s%n" + "Превью: %s")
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

    private boolean isValid(UpdateNotification notification) {
        return notification != null
                && notification.linkId() != null
                && notification.linkId() > 0
                && notification.url() != null
                && !notification.url().isBlank()
                && notification.description() != null
                && !notification.description().isBlank()
                && notification.chatIds() != null
                && !notification.chatIds().isEmpty();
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

    private void notifyLinkProcessingFailure(Link link, String reason) {
        String description = ("Не удалось проверить обновления по ссылке: %s%n" + "Причина: %s")
                .formatted(link.getUrl(), valueOrDash(normalizeReason(reason)))
                .stripTrailing();

        if (!updateSender.send(
                new UpdateNotification(link.getId(), link.getUrl(), description, loadChatIds(link.getId())))) {
            log.atWarn()
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", link.getUrl())
                    .addKeyValue("errorMessage", reason)
                    .log("Failed to notify chats about link processing error");
        }
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        String trimmed = reason.trim();
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT) + trimmed.substring(1);
    }
}
