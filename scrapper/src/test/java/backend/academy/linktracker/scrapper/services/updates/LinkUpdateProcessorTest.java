package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.DetectedUpdate;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.services.LinkService;
import backend.academy.linktracker.scrapper.services.SubscriptionService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkUpdateProcessorTest {

    private static final Long LINK_ID = 10L;
    private static final Long CHAT_ID = 1L;
    private static final String GITHUB_URL = "https://github.com/user/repo";
    private static final Instant CURRENT_UPDATED_AT = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant NEW_UPDATED_AT = Instant.parse("2026-03-10T12:00:00Z");

    private final LinkService linkService = Mockito.mock(LinkService.class);
    private final LinkUpdateHandler firstHandler = Mockito.mock(LinkUpdateHandler.class);
    private final LinkUpdateHandler secondHandler = Mockito.mock(LinkUpdateHandler.class);
    private final SubscriptionService subscriptionService = Mockito.mock(SubscriptionService.class);
    private final SchedulerProperties schedulerProperties = schedulerProperties();
    private final ExecutorService executorService = Executors.newFixedThreadPool(4);
    private final UpdateSender updateSender = Mockito.mock(UpdateSender.class);

    private final LinkUpdateProcessor processor = new LinkUpdateProcessor(
            linkService,
            List.of(firstHandler, secondHandler),
            subscriptionService,
            schedulerProperties,
            executorService,
            updateSender);

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    void process_whenMatchingHandlerFindsUpdateAndNotificationSent_thenUpdatesLinkAndSavesIt() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(true);

        processor.process();

        verify(updateSender)
                .send(argThat(notification -> notification.linkId().equals(LINK_ID)
                        && notification.url().equals(GITHUB_URL)
                        && notification.description().contains("Заголовок: title")
                        && notification.description().contains("Автор: author")
                        && notification.description().contains("Превью: preview")
                        && notification.chatIds().equals(List.of(CHAT_ID))));
        verify(linkService).save(same(link));
        var callOrder = inOrder(updateSender, linkService);
        callOrder.verify(updateSender).send(any(UpdateNotification.class));
        callOrder.verify(linkService).save(same(link));
        assertThat(link.getLastUpdatedAt()).isEqualTo(NEW_UPDATED_AT);
    }

    @Test
    void process_whenNoHandlerSupportsLink_thenDoesNothing() {
        Link link = link("https://example.com/page");
        mockPages(List.of(link));
        when(firstHandler.supports(link.getUrl())).thenReturn(false);
        when(secondHandler.supports(link.getUrl())).thenReturn(false);

        processor.process();

        verify(updateSender, never()).send(any());
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenNotificationSendingFails_thenDoesNotPersistTimestamp() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(false);

        processor.process();

        verify(updateSender).send(any(UpdateNotification.class));
        verify(linkService, never()).save(any());
        assertThat(link.getLastUpdatedAt()).isEqualTo(CURRENT_UPDATED_AT);
    }

    @Test
    void process_whenNotificationSendingFailsForOneLink_thenContinuesProcessingNextLink() {
        Link failedLink = trackedGithubLink();
        Link successfulLink = new Link(20L, "https://github.com/user/another-repo", CURRENT_UPDATED_AT);
        Subscription failedSubscription = trackedSubscription();
        Subscription successfulSubscription = subscription(2L, 20L, 200L);

        mockPages(List.of(failedLink, successfulLink));
        when(firstHandler.supports(any())).thenReturn(true);
        when(firstHandler.checkUpdates(failedLink)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        when(firstHandler.checkUpdates(successfulLink)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        mockSubscriptions(LINK_ID, List.of(failedSubscription));
        mockSubscriptions(20L, List.of(successfulSubscription));
        when(updateSender.send(argThat(notification ->
                        notification != null && notification.linkId().equals(LINK_ID))))
                .thenReturn(false);
        when(updateSender.send(argThat(notification ->
                        notification != null && notification.linkId().equals(20L))))
                .thenReturn(true);

        processor.process();

        verify(linkService).save(successfulLink);
    }

    @Test
    void process_whenNoSubscribersExist_thenPersistsTimestampWithoutTransportCall() {
        Link link = trackedGithubLink();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of());

        processor.process();

        verify(updateSender, never()).send(any());
        verify(linkService).save(same(link));
        assertThat(link.getLastUpdatedAt()).isEqualTo(NEW_UPDATED_AT);
    }

    @Test
    void process_whenUpdatePayloadIsInvalid_thenSkipsNotificationAndDoesNotPersistTimestamp() {
        Link link = link("");
        Subscription subscription = trackedSubscription();
        mockPages(List.of(link));
        when(firstHandler.supports("")).thenReturn(true);
        when(firstHandler.checkUpdates(link)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        mockSubscriptions(LINK_ID, List.of(subscription));

        processor.process();

        verify(updateSender, never()).send(any());
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenSavingUpdatedLinkFails_thenSendsFailureNotification() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));
        doThrow(new IllegalStateException("boom")).when(linkService).save(link);
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(true);

        processor.process();

        verify(updateSender)
                .send(argThat(notification -> notification.linkId().equals(LINK_ID)
                        && notification.url().equals(GITHUB_URL)
                        && notification.chatIds().equals(List.of(CHAT_ID))
                        && notification.description().contains("Не удалось проверить обновления по ссылке")
                        && notification.description().contains("Причина: Boom")));
    }

    @Test
    void process_whenOnlyOldUpdatesReturned_thenSkipsNotification() {
        Link link = trackedGithubLink();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdates(link))
                .thenReturn(List.of(
                        detectedUpdate(CURRENT_UPDATED_AT.minusSeconds(1)), detectedUpdate(CURRENT_UPDATED_AT)));

        processor.process();

        verify(updateSender, never()).send(any());
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenSeveralFreshUpdatesReturned_thenSendsSingleAggregatedMessage() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdates(link))
                .thenReturn(List.of(
                        new DetectedUpdate(
                                CURRENT_UPDATED_AT.minusSeconds(1),
                                "old-title",
                                "old-author",
                                "old-preview",
                                GITHUB_URL),
                        new DetectedUpdate(
                                CURRENT_UPDATED_AT.plusSeconds(60),
                                "first-title",
                                "first-author",
                                "first-preview",
                                GITHUB_URL),
                        new DetectedUpdate(
                                CURRENT_UPDATED_AT.plusSeconds(120),
                                "second-title",
                                "second-author",
                                "second-preview",
                                GITHUB_URL)));
        mockSubscriptions(LINK_ID, List.of(subscription));

        processor.process();

        verify(updateSender)
                .send(argThat(notification -> notification.description().contains("Заголовок: first-title")
                        && notification.description().contains("Заголовок: second-title")
                        && !notification.description().contains("old-title")));
    }

    @Test
    void process_whenFirstMatchingHandlerHandledLink_thenDoesNotConsultNextHandler() {
        Link link = trackedGithubLink();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdates(link)).thenReturn(List.of());

        processor.process();

        verify(secondHandler, never()).supports(any());
        verify(secondHandler, never()).checkUpdates(any());
    }

    @Test
    void process_whenSubscriptionsSpanMultiplePages_thenCollectsAllChatIds() {
        Link link = trackedGithubLink();
        Subscription firstSubscription = trackedSubscription();
        Subscription secondSubscription = subscription(2L, LINK_ID, 200L);
        matchingHandlerFindsUpdate(link);
        when(subscriptionService.getSubscriptionsByLinkIdAfterId(LINK_ID, 500, null))
                .thenReturn(List.of(firstSubscription));
        when(subscriptionService.getSubscriptionsByLinkIdAfterId(LINK_ID, 500, 100L))
                .thenReturn(List.of(secondSubscription));
        when(subscriptionService.getSubscriptionsByLinkIdAfterId(LINK_ID, 500, 200L))
                .thenReturn(List.of());

        processor.process();

        verify(updateSender).send(argThat(notification -> notification.chatIds().equals(List.of(CHAT_ID, 2L))));
    }

    @Test
    void process_whenBatchTasksAreRunning_thenWaitsForTheirCompletion() throws Exception {
        Link firstLink = trackedGithubLink();
        Link secondLink = new Link(20L, "https://github.com/user/another-repo", CURRENT_UPDATED_AT);
        CountDownLatch startedLatch = new CountDownLatch(2);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        mockPages(List.of(firstLink, secondLink));
        when(firstHandler.supports(any())).thenReturn(true);
        when(firstHandler.checkUpdates(any(Link.class))).thenAnswer(invocation -> {
            startedLatch.countDown();
            releaseLatch.await(2, TimeUnit.SECONDS);
            return List.of();
        });

        CompletableFuture<Void> future = CompletableFuture.runAsync(processor::process);

        assertThat(startedLatch.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(future.isDone()).isFalse();

        releaseLatch.countDown();
        future.get(2, TimeUnit.SECONDS);

        assertThat(future.isDone()).isTrue();
    }

    @Test
    void process_whenHandlerThrows_thenSendsFailureNotificationToSubscribers() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdates(link)).thenThrow(new IllegalStateException("boom"));
        mockSubscriptions(LINK_ID, List.of(subscription));
        when(updateSender.send(any(UpdateNotification.class))).thenReturn(true);

        processor.process();

        verify(updateSender)
                .send(argThat(notification -> notification.linkId().equals(LINK_ID)
                        && notification.url().equals(GITHUB_URL)
                        && notification.chatIds().equals(List.of(CHAT_ID))
                        && notification.description().contains("Не удалось проверить обновления по ссылке")
                        && notification.description().contains(GITHUB_URL)
                        && notification.description().contains("Причина: Boom")));
        verify(linkService, never()).save(any());
    }

    private void matchingHandlerFindsUpdate(Link link) {
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdates(link)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
    }

    private void mockPages(List<Link> firstPage) {
        Long lastSeenId = firstPage.isEmpty() ? null : firstPage.getLast().getId();
        when(linkService.getPageAfterId(500, null)).thenReturn(firstPage);
        when(linkService.getPageAfterId(500, lastSeenId)).thenReturn(List.of());
    }

    private void mockSubscriptions(Long linkId, List<Subscription> firstPage) {
        Long lastSeenSubscriptionId =
                firstPage.isEmpty() ? null : firstPage.getLast().getId();
        when(subscriptionService.getSubscriptionsByLinkIdAfterId(linkId, 500, null))
                .thenReturn(firstPage);
        when(subscriptionService.getSubscriptionsByLinkIdAfterId(linkId, 500, lastSeenSubscriptionId))
                .thenReturn(List.of());
    }

    private static Link trackedGithubLink() {
        return link(GITHUB_URL);
    }

    private static Subscription trackedSubscription() {
        return subscription(CHAT_ID, LINK_ID, 100L);
    }

    private static Link link(String url) {
        return new Link(LINK_ID, url, CURRENT_UPDATED_AT);
    }

    private static Subscription subscription(Long chatId, Long linkId, Long subscriptionId) {
        return new Subscription(
                subscriptionId,
                new TelegramChat(chatId),
                new Link(linkId, GITHUB_URL, CURRENT_UPDATED_AT),
                Set.of(new Tag("work")));
    }

    private static DetectedUpdate detectedUpdate(Instant eventTime) {
        return new DetectedUpdate(eventTime, "title", "author", "preview", GITHUB_URL);
    }

    private static SchedulerProperties schedulerProperties() {
        SchedulerProperties properties = new SchedulerProperties();
        properties.setBatchSize(500);
        properties.setParallelism(4);
        return properties;
    }
}
