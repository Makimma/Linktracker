package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class SubscriptionRepositoryTestBase extends IntegrationRepositoryTestBase {

    @Autowired
    protected SubscriptionRepository subscriptionRepository;

    @Autowired
    protected TelegramChatRepository telegramChatRepository;

    @Autowired
    protected LinkRepository linkRepository;

    @Test
    void save_whenSubscriptionIsValid_thenPersistSubscriptionWithTags() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link link = linkRepository.save(new Link("https://example.com", Instant.now()));

        Subscription saved =
                subscriptionRepository.save(new Subscription(chat, link, Set.of(new Tag("java"), new Tag("spring"))));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTelegramChat().getChatId()).isEqualTo(chat.getChatId());
        assertThat(saved.getLink().getId()).isEqualTo(link.getId());
        assertThat(saved.getTags()).extracting(Tag::getName).containsExactlyInAnyOrder("java", "spring");
    }

    @Test
    void findByChatIdAndLinkId_whenSubscriptionExists_thenReturnSubscription() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link link = linkRepository.save(new Link("https://example.com", Instant.now()));
        Subscription saved = subscriptionRepository.save(new Subscription(chat, link, Set.of(new Tag("java"))));

        assertThat(subscriptionRepository.findByChatIdAndLinkId(chat.getChatId(), link.getId()))
                .isPresent()
                .get()
                .satisfies(subscription -> {
                    assertThat(subscription.getId()).isEqualTo(saved.getId());
                    assertThat(subscription.getTags()).extracting(Tag::getName).containsExactly("java");
                });
    }

    @Test
    void findByChatId_whenSubscriptionsExist_thenReturnMatchingSubscriptions() {
        TelegramChat firstChat = telegramChatRepository.save(new TelegramChat(1L));
        TelegramChat secondChat = telegramChatRepository.save(new TelegramChat(2L));
        Link firstLink = linkRepository.save(new Link("https://example-1.com", Instant.now()));
        Link secondLink = linkRepository.save(new Link("https://example-2.com", Instant.now()));
        Link thirdLink = linkRepository.save(new Link("https://example-3.com", Instant.now()));

        Subscription first =
                subscriptionRepository.save(new Subscription(firstChat, firstLink, Set.of(new Tag("java"))));
        Subscription second =
                subscriptionRepository.save(new Subscription(firstChat, secondLink, Set.of(new Tag("spring"))));
        subscriptionRepository.save(new Subscription(secondChat, thirdLink, Set.of(new Tag("kotlin"))));

        List<Subscription> subscriptions = subscriptionRepository.findByChatId(firstChat.getChatId());

        assertThat(subscriptions).extracting(Subscription::getId).containsExactly(first.getId(), second.getId());
    }

    @Test
    void findByLinkIdAfterId_whenCursorIsNull_thenReturnMatchingSubscriptions() {
        TelegramChat firstChat = telegramChatRepository.save(new TelegramChat(1L));
        TelegramChat secondChat = telegramChatRepository.save(new TelegramChat(2L));
        Link sharedLink = linkRepository.save(new Link("https://example.com", Instant.now()));

        Subscription first =
                subscriptionRepository.save(new Subscription(firstChat, sharedLink, Set.of(new Tag("java"))));
        Subscription second =
                subscriptionRepository.save(new Subscription(secondChat, sharedLink, Set.of(new Tag("spring"))));

        List<Subscription> subscriptions = subscriptionRepository.findByLinkIdAfterId(sharedLink.getId(), 10, null);

        assertThat(subscriptions).extracting(Subscription::getId).containsExactly(first.getId(), second.getId());
    }

    @Test
    void existsByLinkId_whenSubscriptionExists_thenReturnTrue() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link link = linkRepository.save(new Link("https://example.com", Instant.now()));
        subscriptionRepository.save(new Subscription(chat, link, Set.of(new Tag("java"))));

        assertThat(subscriptionRepository.existsByLinkId(link.getId())).isTrue();
        assertThat(subscriptionRepository.existsByLinkId(Long.MAX_VALUE)).isFalse();
    }

    @Test
    void deleteById_whenSubscriptionExists_thenRemoveSubscription() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link link = linkRepository.save(new Link("https://example.com", Instant.now()));
        Subscription saved = subscriptionRepository.save(new Subscription(chat, link, Set.of(new Tag("java"))));

        subscriptionRepository.deleteById(saved.getId());

        assertThat(subscriptionRepository.findById(saved.getId())).isEmpty();
    }

    @Test
    void deleteByChatId_whenSubscriptionsExist_thenRemoveAndReturnDeletedSubscriptions() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link firstLink = linkRepository.save(new Link("https://example-1.com", Instant.now()));
        Link secondLink = linkRepository.save(new Link("https://example-2.com", Instant.now()));
        Subscription first = subscriptionRepository.save(new Subscription(chat, firstLink, Set.of(new Tag("java"))));
        Subscription second =
                subscriptionRepository.save(new Subscription(chat, secondLink, Set.of(new Tag("spring"))));

        List<Subscription> deleted = subscriptionRepository.deleteByChatId(chat.getChatId());

        assertThat(deleted).extracting(Subscription::getId).containsExactly(first.getId(), second.getId());
        assertThat(subscriptionRepository.findByChatId(chat.getChatId())).isEmpty();
    }

    @Test
    void findExistingLinkIds_whenSomeLinksExist_thenReturnOnlyExistingIds() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link firstLink = linkRepository.save(new Link("https://example-1.com", Instant.now()));
        Link secondLink = linkRepository.save(new Link("https://example-2.com", Instant.now()));
        subscriptionRepository.save(new Subscription(chat, firstLink, Set.of(new Tag("java"))));
        subscriptionRepository.save(new Subscription(chat, secondLink, Set.of(new Tag("spring"))));

        Set<Long> existing =
                subscriptionRepository.findExistingLinkIds(Set.of(firstLink.getId(), secondLink.getId(), 999L));

        assertThat(existing).containsExactlyInAnyOrder(firstLink.getId(), secondLink.getId());
    }

    @Test
    void findPage_whenOffsetIsShifted_thenReturnNextBatch() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link firstLink = linkRepository.save(new Link("https://example-1.com", Instant.now()));
        Link secondLink = linkRepository.save(new Link("https://example-2.com", Instant.now()));
        Link thirdLink = linkRepository.save(new Link("https://example-3.com", Instant.now()));
        subscriptionRepository.save(new Subscription(chat, firstLink, Set.of(new Tag("java"))));
        subscriptionRepository.save(new Subscription(chat, secondLink, Set.of(new Tag("spring"))));
        Subscription third = subscriptionRepository.save(new Subscription(chat, thirdLink, Set.of(new Tag("kotlin"))));

        List<Subscription> page = subscriptionRepository.findPage(2, 2);

        assertThat(page).hasSize(1);
        assertThat(page.getFirst().getId()).isEqualTo(third.getId());
    }

    @Test
    void findByChatId_whenOffsetIsShifted_thenReturnNextBatch() {
        TelegramChat chat = telegramChatRepository.save(new TelegramChat(1L));
        Link firstLink = linkRepository.save(new Link("https://example-1.com", Instant.now()));
        Link secondLink = linkRepository.save(new Link("https://example-2.com", Instant.now()));
        Link thirdLink = linkRepository.save(new Link("https://example-3.com", Instant.now()));
        subscriptionRepository.save(new Subscription(chat, firstLink, Set.of(new Tag("java"))));
        subscriptionRepository.save(new Subscription(chat, secondLink, Set.of(new Tag("spring"))));
        Subscription third = subscriptionRepository.save(new Subscription(chat, thirdLink, Set.of(new Tag("kotlin"))));

        List<Subscription> page = subscriptionRepository.findByChatId(chat.getChatId(), 2, 2);

        assertThat(page).hasSize(1);
        assertThat(page.getFirst().getId()).isEqualTo(third.getId());
    }

    @Test
    void findByLinkId_whenOffsetIsShifted_thenReturnNextBatch() {
        Link sharedLink = linkRepository.save(new Link("https://example.com", Instant.now()));
        Subscription first = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(1L)), sharedLink, Set.of(new Tag("java"))));
        Subscription second = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(2L)), sharedLink, Set.of(new Tag("spring"))));
        Subscription third = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(3L)), sharedLink, Set.of(new Tag("kotlin"))));

        List<Subscription> page = subscriptionRepository.findByLinkId(sharedLink.getId(), 2, 2);

        assertThat(page).hasSize(1);
        assertThat(page.getFirst().getId()).isEqualTo(third.getId());
        assertThat(page).extracting(Subscription::getId).doesNotContain(first.getId(), second.getId());
    }

    @Test
    void findByLinkIdAfterId_whenLastSeenIdProvided_thenReturnNextBatch() {
        Link sharedLink = linkRepository.save(new Link("https://example.com", Instant.now()));
        Subscription first = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(1L)), sharedLink, Set.of(new Tag("java"))));
        Subscription second = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(2L)), sharedLink, Set.of(new Tag("spring"))));
        Subscription third = subscriptionRepository.save(new Subscription(
                telegramChatRepository.save(new TelegramChat(3L)), sharedLink, Set.of(new Tag("kotlin"))));

        List<Subscription> page = subscriptionRepository.findByLinkIdAfterId(sharedLink.getId(), 2, first.getId());

        assertThat(page).extracting(Subscription::getId).containsExactly(second.getId(), third.getId());
    }
}
