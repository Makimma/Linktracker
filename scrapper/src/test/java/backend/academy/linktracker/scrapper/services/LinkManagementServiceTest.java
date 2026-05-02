package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.cache.LinkListCache;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.mappers.LinkResponseMapper;
import backend.academy.linktracker.scrapper.requests.AddLinkRequest;
import backend.academy.linktracker.scrapper.requests.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.responses.common.LinkResponse;
import backend.academy.linktracker.scrapper.responses.common.ListLinksResponse;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkManagementServiceTest {

    private static final Long CHAT_ID = 1L;
    private static final Long LINK_ID = 10L;
    private static final Long SUBSCRIPTION_ID = 100L;
    private static final String URL = "https://github.com/user/repo";
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private final LinkService linkService = Mockito.mock(LinkService.class);
    private final LinkListCache linkListCache = Mockito.mock(LinkListCache.class);
    private final LinkResponseMapper linkResponseMapper = new LinkResponseMapper();
    private final SubscriptionService subscriptionService = Mockito.mock(SubscriptionService.class);
    private final LinkManagementService service =
            new LinkManagementService(linkService, linkListCache, linkResponseMapper, subscriptionService);

    @Test
    void getLinks_whenCacheHit_thenReturnsCachedResponseWithoutReadingSubscriptions() {
        ListLinksResponse cached = new ListLinksResponse(List.of(new LinkResponse(LINK_ID, URL, List.of("work"))), 1);
        when(linkListCache.get(CHAT_ID)).thenReturn(Optional.of(cached));

        ListLinksResponse result = service.getLinks(CHAT_ID);

        assertThat(result).isSameAs(cached);
        verify(subscriptionService, never()).getSubscriptions(CHAT_ID);
        verify(linkListCache, never()).put(eq(CHAT_ID), any());
    }

    @Test
    void getLinks_whenCacheMiss_thenReadsSubscriptionsAndWritesResponseToCache() {
        Subscription subscription = subscription();
        when(linkListCache.get(CHAT_ID)).thenReturn(Optional.empty());
        when(subscriptionService.getSubscriptions(CHAT_ID)).thenReturn(List.of(subscription));

        ListLinksResponse result = service.getLinks(CHAT_ID);

        assertThat(result.size()).isEqualTo(1);
        assertThat(result.links()).singleElement().satisfies(link -> {
            assertThat(link.id()).isEqualTo(LINK_ID);
            assertThat(link.url()).isEqualTo(URL);
            assertThat(link.tags()).containsExactly("work");
        });
        verify(linkListCache).put(CHAT_ID, result);
    }

    @Test
    void addLink_whenSubscriptionIsCreated_thenEvictsCache() {
        Subscription subscription = subscription();
        AddLinkRequest request = new AddLinkRequest(URL, List.of("work"));
        when(subscriptionService.subscribe(CHAT_ID, URL, List.of("work"))).thenReturn(subscription);

        LinkResponse result = service.addLink(CHAT_ID, request);

        assertThat(result.id()).isEqualTo(LINK_ID);
        assertThat(result.url()).isEqualTo(URL);
        assertThat(result.tags()).containsExactly("work");
        verify(linkListCache).evict(CHAT_ID);
    }

    @Test
    void deleteLink_whenSubscriptionIsRemoved_thenEvictsCache() {
        Link link = link();
        Subscription subscription = subscription();
        RemoveLinkRequest request = new RemoveLinkRequest(URL);
        when(linkService.getLink(URL)).thenReturn(link);
        when(subscriptionService.unsubscribe(CHAT_ID, URL)).thenReturn(subscription);

        LinkResponse result = service.deleteLink(CHAT_ID, request);

        assertThat(result.id()).isEqualTo(LINK_ID);
        assertThat(result.url()).isEqualTo(URL);
        assertThat(result.tags()).containsExactly("work");
        verify(linkListCache).evict(CHAT_ID);
    }

    private static Subscription subscription() {
        return new Subscription(SUBSCRIPTION_ID, new TelegramChat(CHAT_ID), link(), Set.of(new Tag("work")));
    }

    private static Link link() {
        return new Link(LINK_ID, URL, NOW);
    }
}
