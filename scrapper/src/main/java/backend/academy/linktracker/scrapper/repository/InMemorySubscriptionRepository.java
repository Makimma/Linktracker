package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class InMemorySubscriptionRepository implements SubscriptionRepository {

    private final Map<SubscriptionKey, Subscription> storage = new HashMap<>();

    @Override
    public Subscription save(Subscription subscription) {
        storage.put(subscription.getKey(), subscription);
        return subscription;
    }

    @Override
    public List<Subscription> findByChatId(Long chatId) {
        return storage.values().stream()
                .filter(subscription -> subscription.getKey().chatId().equals(chatId))
                .toList();
    }

    @Override
    public List<Subscription> findByLinkId(Long linkId) {
        return storage.values().stream()
                .filter(subscription -> subscription.getKey().linkId().equals(linkId))
                .toList();
    }

    @Override
    public Optional<Subscription> findByChatIdAndLinkId(Long chatId, Long linkId) {
        return Optional.ofNullable(storage.get(new SubscriptionKey(chatId, linkId)));
    }

    @Override
    public boolean existsByLinkId(Long linkId) {
        return storage.values().stream()
                .anyMatch(subscription -> subscription.getKey().linkId().equals(linkId));
    }

    @Override
    public void delete(SubscriptionKey key) {
        storage.remove(key);
    }

    @Override
    public List<Subscription> deleteByChatId(Long chatId) {
        List<SubscriptionKey> keysToDelete = storage.keySet().stream()
                .filter(key -> key.chatId().equals(chatId))
                .toList();

        List<Subscription> deletedSubscriptions =
                keysToDelete.stream().map(storage::remove).toList();

        return deletedSubscriptions;
    }

    @Override
    public List<Subscription> findAll() {
        return storage.values().stream().toList();
    }

    @Override
    public List<Subscription> findByChatIdAndTags(Long chatId, List<String> tags) {
        return findByChatId(chatId).stream()
                .filter((subscription) -> new HashSet<>(subscription.getTags()).containsAll(tags))
                .toList();
    }

    @Override
    public Set<Long> findExistingLinkIds(Set<Long> linkIds) {
        return storage.values().stream()
                .map(subscription -> subscription.getKey().linkId())
                .filter(linkIds::contains)
                .collect(java.util.stream.Collectors.toSet());
    }
}
