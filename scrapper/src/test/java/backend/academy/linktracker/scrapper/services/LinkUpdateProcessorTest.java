package backend.academy.linktracker.scrapper.services;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.bot.BotClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import backend.academy.linktracker.scrapper.handlers.LinkUpdateHandler;
import backend.academy.linktracker.scrapper.requests.LinkUpdate;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkUpdateProcessorTest {

    private static final Long LINK_ID = 10L;
    private static final Long CHAT_ID = 1L;
    private static final String GITHUB_URL = "https://github.com/user/repo";
    private static final Instant CURRENT_UPDATED_AT = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant NEW_UPDATED_AT = Instant.parse("2026-03-10T12:00:00Z");

    private final BotClient botClient = Mockito.mock(BotClient.class);
    private final LinkService linkService = Mockito.mock(LinkService.class);
    private final LinkUpdateHandler firstHandler = Mockito.mock(LinkUpdateHandler.class);
    private final LinkUpdateHandler secondHandler = Mockito.mock(LinkUpdateHandler.class);
    private final SubscriptionService subscriptionService = Mockito.mock(SubscriptionService.class);
    private final LinkUpdateProcessor processor =
            new LinkUpdateProcessor(botClient, linkService, List.of(firstHandler, secondHandler), subscriptionService);

    @Test
    void process_whenMatchingHandlerFindsUpdateAndNotificationSent_thenUpdatesLinkAndSavesIt() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        when(subscriptionService.getSubscriptionsByLinkId(LINK_ID)).thenReturn(List.of(subscription));

        processor.process();

        verify(botClient)
                .sendUpdate(argThat(update -> update.id().equals(LINK_ID)
                        && update.url().equals(GITHUB_URL)
                        && update.tgChatIds().equals(List.of(CHAT_ID))));
        verify(linkService).save(link);
    }

    @Test
    void process_whenNoHandlerSupportsLink_thenDoesNothing() {
        Link link = link("https://example.com/page");
        when(linkService.getAll()).thenReturn(List.of(link));
        when(firstHandler.supports(link.getUrl())).thenReturn(false);
        when(secondHandler.supports(link.getUrl())).thenReturn(false);

        processor.process();

        verify(botClient, never()).sendUpdate(any());
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenBotNotificationFails_thenDoesNotPersistNewTimestamp() {
        Link link = trackedGithubLink();
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        when(subscriptionService.getSubscriptionsByLinkId(LINK_ID)).thenReturn(List.of(subscription));
        doThrow(new IllegalStateException("boom")).when(botClient).sendUpdate(any(LinkUpdate.class));

        processor.process();

        verify(botClient).sendUpdate(any(LinkUpdate.class));
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenBotNotificationFailsForOneLink_thenContinuesProcessingNextLink() {
        Link failedLink = trackedGithubLink();
        Link successfulLink = link("https://github.com/user/another-repo");

        successfulLink.setId(20L);
        Subscription failedSubscription = trackedSubscription();
        Subscription successfulSubscription = subscription(2L, 20L);

        when(linkService.getAll()).thenReturn(List.of(failedLink, successfulLink));
        when(firstHandler.supports(any())).thenReturn(true);
        when(firstHandler.checkUpdate(GITHUB_URL))
            .thenReturn(java.util.Optional.of(NEW_UPDATED_AT));
        when(firstHandler.checkUpdate("https://github.com/user/another-repo"))
            .thenReturn(java.util.Optional.of(NEW_UPDATED_AT));
        when(subscriptionService.getSubscriptionsByLinkId(LINK_ID)).thenReturn(List.of(failedSubscription));
        when(subscriptionService.getSubscriptionsByLinkId(20L)).thenReturn(List.of(successfulSubscription));
        doThrow(new IllegalStateException("boom"))
                .doNothing()
                .when(botClient)
                .sendUpdate(any(LinkUpdate.class));

        processor.process();

        verify(linkService).save(successfulLink);
    }

    @Test
    void process_whenNoSubscribersExist_thenPersistsTimestampWithoutBotCall() {
        Link link = trackedGithubLink();
        matchingHandlerFindsUpdate(link);
        when(subscriptionService.getSubscriptionsByLinkId(LINK_ID)).thenReturn(List.of());

        processor.process();

        verify(botClient, never()).sendUpdate(any());
        verify(linkService).save(link);
    }

    @Test
    void process_whenUpdatePayloadIsInvalid_thenSkipsBotCallAndDoesNotPersistTimestamp() {
        Link link = link("");
        Subscription subscription = trackedSubscription();
        matchingHandlerFindsUpdate(link);
        when(subscriptionService.getSubscriptionsByLinkId(LINK_ID)).thenReturn(List.of(subscription));

        processor.process();

        verify(botClient, never()).sendUpdate(any());
        verify(linkService, never()).save(any());
    }

    @Test
    void process_whenFirstMatchingHandlerHandledLink_thenDoesNotConsultNextHandler() {
        Link link = trackedGithubLink();
        when(linkService.getAll()).thenReturn(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdate(GITHUB_URL)).thenReturn(java.util.Optional.empty());

        processor.process();

        verify(secondHandler, never()).supports(any());
        verify(secondHandler, never()).checkUpdate(any());
    }

    private void matchingHandlerFindsUpdate(Link link) {
        when(linkService.getAll()).thenReturn(List.of(link));
        when(firstHandler.supports(GITHUB_URL)).thenReturn(true);
        when(firstHandler.checkUpdate(GITHUB_URL)).thenReturn(java.util.Optional.of(NEW_UPDATED_AT));
    }

    private static Link trackedGithubLink() {
        return link(GITHUB_URL);
    }

    private static Subscription trackedSubscription() {
        return subscription(CHAT_ID, LINK_ID);
    }

    private static Link link(String url) {
        Link link = new Link(url, CURRENT_UPDATED_AT);
        link.setId(LINK_ID);
        return link;
    }

    private static Subscription subscription(Long chatId, Long linkId) {
        Subscription subscription = new Subscription();
        subscription.setKey(new SubscriptionKey(chatId, linkId));
        subscription.setTags(List.of("work"));
        return subscription;
    }
}
