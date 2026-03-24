package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.SubscriptionKey;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SubscriptionRepository {

    Subscription save(Subscription subscription);

    List<Subscription> findByChatId(Long chatId);

    List<Subscription> findByLinkId(Long linkId);

    Optional<Subscription> findByChatIdAndLinkId(Long chatId, Long linkId);

    boolean existsByLinkId(Long linkId);

    void delete(SubscriptionKey key);

    List<Subscription> deleteByChatId(Long chatId);

    List<Subscription> findAll();

    List<Subscription> findByChatIdAndTags(Long chatId, List<String> tags);

    Set<Long> findExistingLinkIds(Set<Long> linkIds);

    // update
    // Subscription update(Subscription subscription);
}
