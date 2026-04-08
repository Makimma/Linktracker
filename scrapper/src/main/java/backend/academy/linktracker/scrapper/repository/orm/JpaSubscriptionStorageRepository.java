package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Subscription;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaSubscriptionStorageRepository extends JpaRepository<Subscription, Long> {

    @EntityGraph(attributePaths = {"telegramChat", "link", "tags"})
    @Query("select distinct s from Subscription s where s.id = :id")
    Optional<Subscription> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"telegramChat", "link", "tags"})
    @Query("""
        select distinct s
        from Subscription s
        where s.telegramChat.chatId = :chatId
        order by s.id
        """)
    List<Subscription> findAllDetailedByChatId(@Param("chatId") Long chatId);

    @EntityGraph(attributePaths = {"telegramChat", "link", "tags"})
    @Query("""
        select distinct s
        from Subscription s
        where s.telegramChat.chatId = :chatId
          and s.link.id = :linkId
        """)
    Optional<Subscription> findDetailedByChatIdAndLinkId(@Param("chatId") Long chatId, @Param("linkId") Long linkId);

    boolean existsByLinkId(Long linkId);

    @EntityGraph(attributePaths = {"telegramChat", "link", "tags"})
    @Query("""
        select distinct s
        from Subscription s
        order by s.id
        """)
    List<Subscription> findAllDetailed();

    @Query("""
        select s.id
        from Subscription s
        order by s.id
        """)
    List<Long> findPageIds(Pageable pageable);

    @Query("""
        select s.id
        from Subscription s
        where s.telegramChat.chatId = :chatId
        order by s.id
        """)
    List<Long> findPageIdsByChatId(@Param("chatId") Long chatId, Pageable pageable);

    @Query("""
        select s.id
        from Subscription s
        where s.link.id = :linkId
        order by s.id
        """)
    List<Long> findPageIdsByLinkId(@Param("linkId") Long linkId, Pageable pageable);

    @Query("""
        select s.id
        from Subscription s
        where s.link.id = :linkId
          and (:lastSeenSubscriptionId is null or s.id > :lastSeenSubscriptionId)
        order by s.id
        """)
    List<Long> findPageIdsByLinkIdAfterId(
            @Param("linkId") Long linkId,
            @Param("lastSeenSubscriptionId") Long lastSeenSubscriptionId,
            Pageable pageable);

    @EntityGraph(attributePaths = {"telegramChat", "link", "tags"})
    @Query("""
        select distinct s
        from Subscription s
        where s.id in :ids
        order by s.id
        """)
    List<Subscription> findAllDetailedByIds(@Param("ids") List<Long> ids);

    @Query("""
        select distinct s.link.id
        from Subscription s
        where s.link.id in :linkIds
        """)
    List<Long> findExistingLinkIds(@Param("linkIds") Set<Long> linkIds);
}
