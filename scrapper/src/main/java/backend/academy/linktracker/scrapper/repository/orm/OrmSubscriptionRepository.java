package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrmSubscriptionRepository implements SubscriptionRepository {

    private final JpaSubscriptionStorageRepository jpaSubscriptionStorageRepository;
    private final JpaTelegramChatStorageRepository jpaTelegramChatStorageRepository;
    private final JpaLinkStorageRepository jpaLinkStorageRepository;
    private final JpaTagStorageRepository jpaTagStorageRepository;

    @Override
    @Transactional
    public Subscription save(Subscription subscription) {
        TelegramChat chatReference = jpaTelegramChatStorageRepository.getReferenceById(
                subscription.getTelegramChat().getChatId());

        Link linkReference =
                jpaLinkStorageRepository.getReferenceById(subscription.getLink().getId());

        Set<Tag> persistedTags = subscription.getTags().stream()
                .map(this::saveOrReuseTag)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));

        Subscription entity = subscription.getId() == null
                ? new Subscription(chatReference, linkReference, persistedTags)
                : new Subscription(subscription.getId(), chatReference, linkReference, persistedTags);

        Subscription saved = jpaSubscriptionStorageRepository.save(entity);
        return jpaSubscriptionStorageRepository.findDetailedById(saved.getId()).orElseThrow();
    }

    @Override
    public Optional<Subscription> findById(Long id) {
        return jpaSubscriptionStorageRepository.findDetailedById(id);
    }

    @Override
    public List<Subscription> findByChatId(Long chatId) {
        return jpaSubscriptionStorageRepository.findAllDetailedByChatId(chatId);
    }

    @Override
    public List<Subscription> findByLinkId(Long linkId) {
        return jpaSubscriptionStorageRepository.findAllDetailedByLinkId(linkId);
    }

    @Override
    public Optional<Subscription> findByChatIdAndLinkId(Long chatId, Long linkId) {
        return jpaSubscriptionStorageRepository.findDetailedByChatIdAndLinkId(chatId, linkId);
    }

    @Override
    public boolean existsByLinkId(Long linkId) {
        return jpaSubscriptionStorageRepository.existsByLinkId(linkId);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        jpaSubscriptionStorageRepository.deleteById(id);
    }

    @Override
    @Transactional
    public List<Subscription> deleteByChatId(Long chatId) {
        List<Subscription> subscriptions = findByChatId(chatId);
        jpaSubscriptionStorageRepository.deleteAllInBatch(subscriptions);
        return subscriptions;
    }

    @Override
    public List<Subscription> findAll() {
        return jpaSubscriptionStorageRepository.findAllDetailed();
    }

    @Override
    public Set<Long> findExistingLinkIds(Set<Long> linkIds) {
        if (linkIds == null || linkIds.isEmpty()) {
            return Set.of();
        }

        return new HashSet<>(jpaSubscriptionStorageRepository.findExistingLinkIds(linkIds));
    }

    @Override
    public List<Subscription> findPage(int limit, long offset) {
        return loadDetailedSubscriptions(jpaSubscriptionStorageRepository.findPageIds(pageRequest(limit, offset)));
    }

    @Override
    public List<Subscription> findByChatId(Long chatId, int limit, long offset) {
        return loadDetailedSubscriptions(
                jpaSubscriptionStorageRepository.findPageIdsByChatId(chatId, pageRequest(limit, offset)));
    }

    @Override
    public List<Subscription> findByLinkId(Long linkId, int limit, long offset) {
        return loadDetailedSubscriptions(
                jpaSubscriptionStorageRepository.findPageIdsByLinkId(linkId, pageRequest(limit, offset)));
    }

    private Tag saveOrReuseTag(Tag tag) {
        return jpaTagStorageRepository.findByName(tag.getName()).orElseGet(() -> jpaTagStorageRepository.save(tag));
    }

    private List<Subscription> loadDetailedSubscriptions(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }

        return jpaSubscriptionStorageRepository.findAllDetailedByIds(ids);
    }

    private PageRequest pageRequest(int limit, long offset) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be non-negative");
        }
        if (offset % limit != 0) {
            throw new IllegalArgumentException("offset must be a multiple of limit");
        }

        return PageRequest.of(Math.toIntExact(offset / limit), limit, Sort.by(Sort.Direction.ASC, "id"));
    }
}
