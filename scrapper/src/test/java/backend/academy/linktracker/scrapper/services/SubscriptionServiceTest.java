package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.ConflictException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class SubscriptionServiceTest {

    private static final Long CHAT_ID = 1L;
    private static final Long SUBSCRIPTION_ID = 100L;
    private static final Long LINK_ID = 10L;
    private static final String URL = "https://github.com/user/repo";
    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private LinkService linkService;
    private TelegramChatService telegramChatService;
    private SubscriptionRepository subscriptionRepository;
    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        linkService = Mockito.mock(LinkService.class);
        telegramChatService = Mockito.mock(TelegramChatService.class);
        subscriptionRepository = Mockito.mock(SubscriptionRepository.class);
        service = new SubscriptionService(
                Clock.fixed(NOW, ZoneOffset.UTC), linkService, telegramChatService, subscriptionRepository);
    }

    @Test
    void subscribe_whenChatExistsAndLinkIsNew_thenCreatesSubscription() {
        Link link = link(LINK_ID, URL);
        existingChat();
        when(linkService.getOrCreate(any(Link.class))).thenReturn(link);
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.empty());
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, Subscription.class));

        Subscription result = service.subscribe(CHAT_ID, URL, List.of("work"));

        ArgumentCaptor<Link> linkCaptor = ArgumentCaptor.forClass(Link.class);
        verify(linkService).getOrCreate(linkCaptor.capture());
        assertThat(linkCaptor.getValue().getUrl()).isEqualTo(URL);
        assertThat(linkCaptor.getValue().getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(result.getTelegramChat().getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getLink().getId()).isEqualTo(LINK_ID);
        assertThat(result.getTags().stream().map(Tag::getName).collect(Collectors.toSet()))
                .containsExactly("work");
    }

    @Test
    void subscribe_whenSubscriptionAlreadyExists_thenThrowsAlreadyExistsException() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(SUBSCRIPTION_ID, LINK_ID, URL, List.of("work"));
        existingChat();
        existingLink(link);
        existingSubscription(existing);

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Subscription already exists: chatId=" + CHAT_ID + ", linkId=" + LINK_ID + ", url=" + URL);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void subscribe_whenConcurrentDuplicateIsDetectedByDatabase_thenThrowsConflictException() {
        Link link = link(LINK_ID, URL);
        existingChat();
        existingLink(link);
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.empty());
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "duplicate key",
                        new ConstraintViolationException(
                                "duplicate key", new SQLException("duplicate key"), "uq_subscription_chat_link")));

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Subscription already exists: chatId=" + CHAT_ID + ", linkId=" + LINK_ID + ", url=" + URL);
    }

    @Test
    void subscribe_whenDataIntegrityViolationIsNotDuplicateSubscription_thenRethrowsOriginalException() {
        Link link = link(LINK_ID, URL);
        existingChat();
        existingLink(link);
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.empty());
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "tag check violation",
                new ConstraintViolationException(
                        "tag check violation", new SQLException("tag check violation"), "chk_tag_name_length"));
        when(subscriptionRepository.save(any(Subscription.class))).thenThrow(exception);

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isSameAs(exception);
    }

    @Test
    void subscribe_whenChatDoesNotExist_thenThrowsNotFoundException() {
        when(telegramChatService.exists(CHAT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.subscribe(CHAT_ID, URL, List.of("work")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist: chatId=" + CHAT_ID);
    }

    @Test
    void unsubscribe_whenLastSubscriptionRemoved_thenDeletesLink() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(SUBSCRIPTION_ID, LINK_ID, URL, List.of("work"));
        existingChat();
        existingTrackedLink(link);
        existingSubscription(existing);
        when(subscriptionRepository.existsByLinkId(LINK_ID)).thenReturn(false);

        Subscription result = service.unsubscribe(CHAT_ID, URL);

        verify(subscriptionRepository).deleteById(SUBSCRIPTION_ID);
        verify(linkService).delete(link);
        assertThat(result).isSameAs(existing);
    }

    @Test
    void unsubscribe_whenOtherSubscribersRemain_thenDoesNotDeleteLink() {
        Link link = link(LINK_ID, URL);
        Subscription existing = subscription(SUBSCRIPTION_ID, LINK_ID, URL, List.of("work"));
        existingChat();
        existingTrackedLink(link);
        existingSubscription(existing);
        when(subscriptionRepository.existsByLinkId(LINK_ID)).thenReturn(true);

        service.unsubscribe(CHAT_ID, URL);

        verify(subscriptionRepository).deleteById(SUBSCRIPTION_ID);
        verify(linkService, never()).delete(any());
    }

    @Test
    void removeAllByChatId_whenSomeLinksBecomeUnused_thenDeletesOnlyUnusedLinks() {
        Subscription first = subscription(100L, 10L, "https://github.com/user/repo1", List.of("work"));
        Subscription second = subscription(101L, 20L, "https://github.com/user/repo2", List.of("docs"));
        when(subscriptionRepository.deleteByChatId(CHAT_ID)).thenReturn(List.of(first, second));
        when(subscriptionRepository.findExistingLinkIds(Set.of(10L, 20L))).thenReturn(Set.of(20L));

        service.removeSubscriptionsByChatId(CHAT_ID);

        verify(linkService).deleteAllByIds(Set.of(10L));
    }

    private void existingChat() {
        when(telegramChatService.exists(CHAT_ID)).thenReturn(true);
    }

    private void existingLink(Link link) {
        when(linkService.getOrCreate(any(Link.class))).thenReturn(link);
    }

    private void existingTrackedLink(Link link) {
        when(linkService.getLink(URL)).thenReturn(link);
    }

    private void existingSubscription(Subscription subscription) {
        when(subscriptionRepository.findByChatIdAndLinkId(CHAT_ID, LINK_ID)).thenReturn(Optional.of(subscription));
    }

    private static Link link(Long id, String url) {
        return new Link(id, url, NOW);
    }

    private static Subscription subscription(Long subscriptionId, Long linkId, String url, List<String> tags) {
        return new Subscription(
                subscriptionId,
                new TelegramChat(CHAT_ID),
                new Link(linkId, url, NOW),
                tags.stream().map(Tag::new).collect(Collectors.toSet()));
    }
}
