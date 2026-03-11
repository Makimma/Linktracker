package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class SubscriptionServiceTest {

    private static final Long CHAT_ID = 1L;
    private static final Long LINK_ID = 10L;
    private static final String URL = "https://github.com/user/repo";
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private LinkService linkService;
    private TelegramChatRepository telegramChatRepository;
    private SubscriptionRepository subscriptionRepository;
    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        linkService = Mockito.mock(LinkService.class);
        telegramChatRepository = Mockito.mock(TelegramChatRepository.class);
        subscriptionRepository = Mockito.mock(SubscriptionRepository.class);
        service = new SubscriptionService(
                Clock.fixed(NOW, ZoneOffset.UTC), linkService, telegramChatRepository, subscriptionRepository);
    }

    @Test
    void subscribe_whenChatExistsAndLinkIsNew_thenCreatesSubscription() {
        Link link = link(LINK_ID, URL);
        existingChat();
        when(linkService.findByUrl(URL)).thenReturn(Optional.empty());
        when(linkService.save(any(Link.class))).thenReturn(link);
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.empty());
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, Subscription.class));

        Subscription result = service.subscribe(CHAT_ID, URL, List.of("work"));

        ArgumentCaptor<Link> linkCaptor = ArgumentCaptor.forClass(Link.class);
        verify(linkService).save(linkCaptor.capture());
        assertThat(linkCaptor.getValue().getUrl()).isEqualTo(URL);
        assertThat(linkCaptor.getValue().getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(result.getKey()).isEqualTo(new SubscriptionKey(CHAT_ID, LINK_ID));
        assertThat(result.getTags()).containsExactly("work");
    }

    @Test
    void subscribe_whenSubscriptionAlreadyExists_thenThrowsAlreadyExistsException() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(LINK_ID, List.of("work"));
        existingChat();
        existingLink(link);
        existingSubscription(existing);

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Already subscribed to this link");

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void subscribe_whenChatDoesNotExist_thenThrowsNotFoundException() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist");
    }

    @Test
    void unsubscribe_whenLastSubscriptionRemoved_thenDeletesLink() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(LINK_ID, List.of("work"));
        existingChat();
        existingTrackedLink(link);
        existingSubscription(existing);
        when(subscriptionRepository.existsByLinkId(LINK_ID)).thenReturn(false);

        Subscription result = service.unsubscribe(CHAT_ID, URL);

        verify(subscriptionRepository).delete(new SubscriptionKey(CHAT_ID, LINK_ID));
        verify(linkService).delete(link);
        assertThat(result).isSameAs(existing);
    }

    @Test
    void unsubscribe_whenOtherSubscribersRemain_thenDoesNotDeleteLink() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(LINK_ID, List.of("work"));
        existingChat();
        existingTrackedLink(link);
        existingSubscription(existing);
        when(subscriptionRepository.existsByLinkId(LINK_ID)).thenReturn(true);

        service.unsubscribe(CHAT_ID, URL);

        verify(subscriptionRepository).delete(new SubscriptionKey(CHAT_ID, LINK_ID));
        verify(linkService, never()).delete(any());
    }

    @Test
    void removeAllByChatId_whenSomeLinksBecomeUnused_thenDeletesOnlyUnusedLinks() {
        Subscription first = subscription(10L, List.of("work"));
        Subscription second = subscription(20L, List.of("docs"));
        Link firstLink = link(10L, "https://github.com/user/repo1");
        when(subscriptionRepository.deleteByChatId(CHAT_ID)).thenReturn(List.of(first, second));
        when(subscriptionRepository.existsByLinkId(10L)).thenReturn(false);
        when(subscriptionRepository.existsByLinkId(20L)).thenReturn(true);
        when(linkService.getLink(10L)).thenReturn(firstLink);

        service.removeAllByChatId(CHAT_ID);

        verify(linkService).delete(firstLink);
        verify(linkService, never()).getLink(20L);
    }

    private void existingChat() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(true);
    }

    private void existingLink(Link link) {
        when(linkService.findByUrl(URL)).thenReturn(Optional.of(link));
    }

    private void existingTrackedLink(Link link) {
        when(linkService.getLink(URL)).thenReturn(link);
    }

    private void existingSubscription(Subscription subscription) {
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.of(subscription));
    }

    private static Link link(Long id, String url) {
        Link link = new Link(url, NOW);
        link.setId(id);
        return link;
    }

    private static Subscription subscription(Long linkId, List<String> tags) {
        Subscription subscription = new Subscription();
        subscription.setKey(new SubscriptionKey(SubscriptionServiceTest.CHAT_ID, linkId));
        subscription.setTags(tags);
        return subscription;
    }
}
