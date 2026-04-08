package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.ConflictException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubscriptionService {

    private final Clock clock;
    private final LinkService linkService;
    private final TelegramChatService telegramChatService;
    private final SubscriptionRepository subscriptionRepository;

    @Transactional
    public Subscription subscribe(Long chatId, String url, List<String> tags) {
        ensureChatExists(chatId);

        Link link = linkService.getOrCreate(new Link(url, clock.instant()));

        subscriptionRepository.findByChatIdAndLinkId(chatId, link.getId()).ifPresent(subscription -> {
            throw new AlreadyExistsException(
                    "Subscription already exists: chatId=" + chatId + ", linkId=" + link.getId() + ", url=" + url);
        });

        Set<Tag> tagEntities = tags == null
                ? Set.of()
                : tags.stream()
                        .map(String::trim)
                        .filter(tag -> !tag.isBlank())
                        .distinct()
                        .map(Tag::new)
                        .collect(Collectors.toSet());

        Subscription subscription = new Subscription(new TelegramChat(chatId), link, tagEntities);

        try {
            return subscriptionRepository.save(subscription);
        } catch (DataIntegrityViolationException ex) {
            if (isConstraintViolation(ex, "uq_subscription_chat_link")) {
                throw new ConflictException(
                        "Subscription already exists: chatId=" + chatId + ", linkId=" + link.getId() + ", url=" + url);
            }
            throw ex;
        }
    }

    @Transactional
    public Subscription unsubscribe(Long chatId, String url) {
        ensureChatExists(chatId);

        Link link = linkService.getLink(url);

        Subscription subscription = subscriptionRepository
                .findByChatIdAndLinkId(chatId, link.getId())
                .orElseThrow(() -> new NotFoundException(
                        "Subscription not found: chatId=" + chatId + ", linkId=" + link.getId() + ", url=" + url));
        subscriptionRepository.deleteById(subscription.getId());

        if (!subscriptionRepository.existsByLinkId(link.getId())) {
            linkService.delete(link);
        }

        return subscription;
    }

    public List<Subscription> getSubscriptions(Long chatId) {
        ensureChatExists(chatId);

        return subscriptionRepository.findByChatId(chatId);
    }

    public List<Subscription> getSubscriptionsByLinkIdAfterId(Long linkId, int limit, Long lastSeenSubscriptionId) {
        return subscriptionRepository.findByLinkIdAfterId(linkId, limit, lastSeenSubscriptionId);
    }

    @Transactional
    public void removeSubscriptionsByChatId(Long chatId) {
        List<Subscription> removedSubscriptions = subscriptionRepository.deleteByChatId(chatId);
        Set<Long> affectedLinkIds = removedSubscriptions.stream()
                .map(Subscription::getLink)
                .map(Link::getId)
                .collect(Collectors.toSet());

        Set<Long> stillUsedLinkIds = subscriptionRepository.findExistingLinkIds(affectedLinkIds);
        Set<Long> orphanedLinkIds = new HashSet<>(affectedLinkIds);
        orphanedLinkIds.removeAll(stillUsedLinkIds);

        linkService.deleteAllByIds(orphanedLinkIds);
    }

    private void ensureChatExists(Long chatId) {
        if (!telegramChatService.exists(chatId)) {
            throw new NotFoundException("Chat doesn't exist: chatId=" + chatId);
        }
    }

    private boolean isConstraintViolation(Throwable ex, String constraintName) {
        Throwable current = ex;

        while (current != null) {
            if (current instanceof ConstraintViolationException constraintViolationException
                    && constraintName.equals(constraintViolationException.getConstraintName())) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }
}
