package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Subscription;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SubscriptionRepository {

    Subscription save(Subscription subscription);

    Optional<Subscription> findById(Long id);

    List<Subscription> findByChatId(Long chatId);

    Optional<Subscription> findByChatIdAndLinkId(Long chatId, Long linkId);

    boolean existsByLinkId(Long linkId);

    void deleteById(Long id);

    List<Subscription> deleteByChatId(Long chatId);

    List<Subscription> findAll();

    Set<Long> findExistingLinkIds(Set<Long> linkIds);

    List<Subscription> findPage(int limit, long offset);

    List<Subscription> findByChatId(Long chatId, int limit, long offset);

    List<Subscription> findByLinkId(Long linkId, int limit, long offset);

    List<Subscription> findByLinkIdAfterId(Long linkId, int limit, Long lastSeenSubscriptionId);
}
