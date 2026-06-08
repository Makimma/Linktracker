package backend.academy.linktracker.scrapper.services.updates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import backend.academy.linktracker.scrapper.models.UpdateNotification;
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
import org.mockito.ArgumentCaptor;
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
    private final LinkUpdateOutboxService linkUpdateOutboxService = Mockito.mock(LinkUpdateOutboxService.class);

    private final LinkUpdateProcessor processor = new LinkUpdateProcessor(
            linkService,
            List.of(firstHandler, secondHandler),
            subscriptionService,
            schedulerProperties,
            executorService,
            linkUpdateOutboxService);

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    void process_whenMatchingHandlerFindsUpdate_thenSavesLinkAndOutboxMessage() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));

        processor.process();

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(
                        same(link),
                        eq(NEW_UPDATED_AT),
                        argThat(update -> update.linkId().equals(LINK_ID)
                                && update.url().equals(GITHUB_URL)
                                && update.description().contains("Заголовок: title")
                                && update.description().contains("Автор: author")
                                && update.description().contains("Превью: preview")
                                && update.chatIds().equals(List.of(CHAT_ID))));
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenNoHandlerSupportsLink_thenDoesNothing() {
        Link link = link("https://example.com/page");
        mockPages(List.of(link));
        when(firstHandler.supports(link.getUrl())).thenReturn(false);
        when(secondHandler.supports(link.getUrl())).thenReturn(false);

        processor.process();

        verify(linkService, never()).save(any());
        verify(linkUpdateOutboxService, never()).saveLinkUpdateAndOutboxMessage(any(), any(), any());
    }

    @Test
    void process_whenOutboxSaveFails_thenSavesFailureNotificationToOutbox() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));
        doThrow(new IllegalStateException("boom"))
                .when(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(same(link), eq(NEW_UPDATED_AT), any());
        when(linkUpdateOutboxService.saveLinkUpdateAndOutboxMessage(same(link), eq(CURRENT_UPDATED_AT), any()))
                .thenReturn(true);

        processor.process();

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(
                        same(link),
                        eq(CURRENT_UPDATED_AT),
                        argThat(notification -> notification.linkId().equals(LINK_ID)
                                && notification.url().equals(GITHUB_URL)
                                && notification.chatIds().equals(List.of(CHAT_ID))
                                && notification.description().contains(GITHUB_URL)));
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenOutboxSaveFailsForOneLink_thenContinuesProcessingNextLink() {
        Link failedLink = trackedGithubLink();
        Link successfulLink = new Link(20L, "https://github.com/user/another-repo", CURRENT_UPDATED_AT);
        Subscription failedSubscription = trackedSubscription();
        Subscription successfulSubscription = subscription(2L, 20L, 200L);

        mockPages(List.of(failedLink, successfulLink));
        when(firstHandler.supports(any())).thenReturn(true);
        when(firstHandler.fetchUpdates(failedLink)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        when(firstHandler.fetchUpdates(successfulLink)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        mockSubscriptions(LINK_ID, List.of(failedSubscription));
        mockSubscriptions(20L, List.of(successfulSubscription));
        doThrow(new IllegalStateException("boom"))
                .when(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(same(failedLink), eq(NEW_UPDATED_AT), any());
        when(linkUpdateOutboxService.saveLinkUpdateAndOutboxMessage(same(failedLink), eq(CURRENT_UPDATED_AT), any()))
                .thenReturn(true);

        processor.process();

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(
                        same(successfulLink), eq(NEW_UPDATED_AT), argThat(update -> update.linkId()
                                .equals(20L)));
    }

    @Test
    void process_whenUpdatePayloadIsInvalid_thenSkipsNotificationAndDoesNotPersistTimestamp() {
        Link link = link("");
        Subscription subscription = trackedSubscription();
        mockPages(List.of(link));
        when(firstHandler.supports("")).thenReturn(true);
        when(firstHandler.fetchUpdates(link)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
        mockSubscriptions(LINK_ID, List.of(subscription));

        processor.process();

        verify(linkService, never()).save(any());
        verify(linkUpdateOutboxService, never()).saveLinkUpdateAndOutboxMessage(any(), any(), any());
    }

    @Test
    void process_whenSavingUpdatedLinkFails_thenSavesFailureNotificationToOutbox() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        mockSubscriptions(LINK_ID, List.of(subscription));
        doThrow(new IllegalStateException("boom"))
                .when(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(same(link), eq(NEW_UPDATED_AT), any());
        when(linkUpdateOutboxService.saveLinkUpdateAndOutboxMessage(same(link), eq(CURRENT_UPDATED_AT), any()))
                .thenReturn(true);

        processor.process();

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(
                        same(link),
                        eq(CURRENT_UPDATED_AT),
                        argThat(notification -> notification.linkId().equals(LINK_ID)
                                && notification.url().equals(GITHUB_URL)
                                && notification.chatIds().equals(List.of(CHAT_ID))
                                && notification.description().contains(GITHUB_URL)));
    }

    @Test
    void process_whenOnlyOldUpdatesReturned_thenSkipsNotification() {
        Link link = trackedGithubLink();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.fetchUpdates(link)).thenReturn(List.of());

        processor.process();

        verify(linkService, never()).save(any());
        verify(linkUpdateOutboxService, never()).saveLinkUpdateAndOutboxMessage(any(), any(), any());
    }

    @Test
    void process_whenSeveralFreshUpdatesReturned_thenSavesRawMessageForEachUpdate() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.fetchUpdates(link))
                .thenReturn(List.of(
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

        ArgumentCaptor<UpdateNotification> notificationCaptor = ArgumentCaptor.forClass(UpdateNotification.class);
        verify(linkUpdateOutboxService, times(2))
                .saveLinkUpdateAndOutboxMessage(
                        same(link), eq(CURRENT_UPDATED_AT.plusSeconds(120)), notificationCaptor.capture());

        assertThat(notificationCaptor.getAllValues())
                .extracting(UpdateNotification::author)
                .containsExactly("first-author", "second-author");
        assertThat(notificationCaptor.getAllValues())
                .extracting(UpdateNotification::description)
                .allSatisfy(description -> assertThat(description).doesNotContain("old-title"))
                .anySatisfy(description -> assertThat(description).contains("Заголовок: first-title"))
                .anySatisfy(description -> assertThat(description).contains("Заголовок: second-title"));
    }

    @Test
    void process_whenFirstMatchingHandlerHandledLink_thenDoesNotConsultNextHandler() {
        Link link = trackedGithubLink();
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.fetchUpdates(link)).thenReturn(List.of());

        processor.process();

        verify(secondHandler, never()).supports(any());
        verify(secondHandler, never()).fetchUpdates(any());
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

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(same(link), eq(NEW_UPDATED_AT), argThat(update -> update.chatIds()
                        .equals(List.of(CHAT_ID, 2L))));
    }

    @Test
    void process_whenBatchTasksAreRunning_thenWaitsForTheirCompletion() throws Exception {
        Link firstLink = trackedGithubLink();
        Link secondLink = new Link(20L, "https://github.com/user/another-repo", CURRENT_UPDATED_AT);
        CountDownLatch startedLatch = new CountDownLatch(2);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        mockPages(List.of(firstLink, secondLink));
        when(firstHandler.supports(any())).thenReturn(true);
        when(firstHandler.fetchUpdates(any(Link.class))).thenAnswer(invocation -> {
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
        when(firstHandler.fetchUpdates(link)).thenThrow(new IllegalStateException("boom"));
        mockSubscriptions(LINK_ID, List.of(subscription));
        when(linkUpdateOutboxService.saveLinkUpdateAndOutboxMessage(same(link), eq(CURRENT_UPDATED_AT), any()))
                .thenReturn(true);

        processor.process();

        verify(linkUpdateOutboxService)
                .saveLinkUpdateAndOutboxMessage(
                        same(link),
                        eq(CURRENT_UPDATED_AT),
                        argThat(notification -> notification.linkId().equals(LINK_ID)
                                && notification.url().equals(GITHUB_URL)
                                && notification.chatIds().equals(List.of(CHAT_ID))
                                && notification.description().contains(GITHUB_URL)));
        verify(linkService, never()).save(any());
    }

    private void matchingHandlerFindsUpdate(Link link) {
        mockPages(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.fetchUpdates(link)).thenReturn(List.of(detectedUpdate(NEW_UPDATED_AT)));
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
        properties.setLinkBatchSize(500);
        properties.setChatBatchSize(500);
        properties.setThreadCount(4);
        return properties;
    }
}
