package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.entities.Subscription;
import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.repository.SubscriptionRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "sql", matchIfMissing = true)
@Transactional(readOnly = true)
public class SqlSubscriptionRepository implements SubscriptionRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final SqlTagRepository sqlTagRepository;

    @Override
    @Transactional
    public Subscription save(Subscription subscription) {
        Set<Tag> persistedTags = new HashSet<>(sqlTagRepository.saveAll(subscription.getTags().stream().toList()));

        Long subscriptionId = subscription.getId() == null ? insertSubscription(subscription) : updateSubscription(subscription);
        replaceSubscriptionTags(subscriptionId, persistedTags);

        return findById(subscriptionId).orElseThrow();
    }

    @Override
    public Optional<Subscription> findById(Long id) {
        return querySubscriptions(
                        """
                        select s.id as subscription_id,
                               tc.chat_id,
                               l.id as link_id,
                               l.url,
                               l.last_updated_at,
                               t.id as tag_id,
                               t.name as tag_name
                        from subscription s
                        join telegram_chat tc on tc.chat_id = s.chat_id
                        join link l on l.id = s.link_id
                        left join subscription_tag st on st.subscription_id = s.id
                        left join tag t on t.id = st.tag_id
                        where s.id = :id
                        order by s.id, t.id
                        """,
                        new MapSqlParameterSource().addValue("id", id))
                .stream()
                .findFirst();
    }

    @Override
    public List<Subscription> findByChatId(Long chatId) {
        return querySubscriptions(
                """
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                where s.chat_id = :chatId
                order by s.id, t.id
                """,
                new MapSqlParameterSource().addValue("chatId", chatId));
    }

    @Override
    public List<Subscription> findByLinkId(Long linkId) {
        return querySubscriptions(
                """
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                where s.link_id = :linkId
                order by s.id, t.id
                """,
                new MapSqlParameterSource().addValue("linkId", linkId));
    }

    @Override
    public Optional<Subscription> findByChatIdAndLinkId(Long chatId, Long linkId) {
        return querySubscriptions(
                        """
                        select s.id as subscription_id,
                               tc.chat_id,
                               l.id as link_id,
                               l.url,
                               l.last_updated_at,
                               t.id as tag_id,
                               t.name as tag_name
                        from subscription s
                        join telegram_chat tc on tc.chat_id = s.chat_id
                        join link l on l.id = s.link_id
                        left join subscription_tag st on st.subscription_id = s.id
                        left join tag t on t.id = st.tag_id
                        where s.chat_id = :chatId
                          and s.link_id = :linkId
                        order by s.id, t.id
                        """,
                        new MapSqlParameterSource()
                                .addValue("chatId", chatId)
                                .addValue("linkId", linkId))
                .stream()
                .findFirst();
    }

    @Override
    public boolean existsByLinkId(Long linkId) {
        String sql = """
            select exists(
                select 1
                from subscription
                where link_id = :linkId
            )
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("linkId", linkId);

        Boolean exists = jdbcTemplate.queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        String sql = """
            delete from subscription
            where id = :id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("id", id);

        jdbcTemplate.update(sql, params);
    }

    @Override
    @Transactional
    public List<Subscription> deleteByChatId(Long chatId) {
        List<Subscription> subscriptions = findByChatId(chatId);

        String sql = """
            delete from subscription
            where chat_id = :chatId
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("chatId", chatId);

        jdbcTemplate.update(sql, params);
        return subscriptions;
    }

    @Override
    public List<Subscription> findAll() {
        return querySubscriptions(
                """
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                order by s.id, t.id
                """,
                new MapSqlParameterSource());
    }

    @Override
    public Set<Long> findExistingLinkIds(Set<Long> linkIds) {
        if (linkIds == null || linkIds.isEmpty()) {
            return Set.of();
        }

        String sql = """
            select distinct link_id
            from subscription
            where link_id in (:linkIds)
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("linkIds", linkIds);

        return new HashSet<>(jdbcTemplate.query(sql, params, (rs, rowNum) -> rs.getLong("link_id")));
    }

    @Override
    public List<Subscription> findPage(int limit, long offset) {
        return querySubscriptions(
                """
                with paged_subscription_ids as (
                    select s.id
                    from subscription s
                    order by s.id
                    limit :limit offset :offset
                )
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join paged_subscription_ids psi on psi.id = s.id
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                order by s.id, t.id
                """,
                new MapSqlParameterSource()
                        .addValue("limit", limit)
                        .addValue("offset", offset));
    }

    @Override
    public List<Subscription> findByChatId(Long chatId, int limit, long offset) {
        return querySubscriptions(
                """
                with paged_subscription_ids as (
                    select s.id
                    from subscription s
                    where s.chat_id = :chatId
                    order by s.id
                    limit :limit offset :offset
                )
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join paged_subscription_ids psi on psi.id = s.id
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                order by s.id, t.id
                """,
                new MapSqlParameterSource()
                        .addValue("chatId", chatId)
                        .addValue("limit", limit)
                        .addValue("offset", offset));
    }

    @Override
    public List<Subscription> findByLinkId(Long linkId, int limit, long offset) {
        return querySubscriptions(
                """
                with paged_subscription_ids as (
                    select s.id
                    from subscription s
                    where s.link_id = :linkId
                    order by s.id
                    limit :limit offset :offset
                )
                select s.id as subscription_id,
                       tc.chat_id,
                       l.id as link_id,
                       l.url,
                       l.last_updated_at,
                       t.id as tag_id,
                       t.name as tag_name
                from subscription s
                join paged_subscription_ids psi on psi.id = s.id
                join telegram_chat tc on tc.chat_id = s.chat_id
                join link l on l.id = s.link_id
                left join subscription_tag st on st.subscription_id = s.id
                left join tag t on t.id = st.tag_id
                order by s.id, t.id
                """,
                new MapSqlParameterSource()
                        .addValue("linkId", linkId)
                        .addValue("limit", limit)
                        .addValue("offset", offset));
    }

    private Long insertSubscription(Subscription subscription) {
        String sql = """
            insert into subscription(chat_id, link_id)
            values (:chatId, :linkId)
            returning id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("chatId", subscription.getTelegramChat().getChatId())
                .addValue("linkId", subscription.getLink().getId());

        return jdbcTemplate.queryForObject(sql, params, Long.class);
    }

    private Long updateSubscription(Subscription subscription) {
        String sql = """
            update subscription
            set chat_id = :chatId,
                link_id = :linkId
            where id = :id
            returning id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", subscription.getId())
                .addValue("chatId", subscription.getTelegramChat().getChatId())
                .addValue("linkId", subscription.getLink().getId());

        return jdbcTemplate.queryForObject(sql, params, Long.class);
    }

    private void replaceSubscriptionTags(Long subscriptionId, Set<Tag> tags) {
        jdbcTemplate.update(
                """
                delete from subscription_tag
                where subscription_id = :subscriptionId
                """,
                new MapSqlParameterSource().addValue("subscriptionId", subscriptionId));

        if (tags == null || tags.isEmpty()) {
            return;
        }

        String sql = """
            insert into subscription_tag(subscription_id, tag_id)
            values (:subscriptionId, :tagId)
            on conflict (subscription_id, tag_id) do nothing
            """;

        for (Tag tag : tags) {
            jdbcTemplate.update(
                    sql,
                    new MapSqlParameterSource()
                            .addValue("subscriptionId", subscriptionId)
                            .addValue("tagId", tag.getId()));
        }
    }

    private List<Subscription> querySubscriptions(String sql, MapSqlParameterSource params) {
        return jdbcTemplate.query(sql, params, rs -> {
            Map<Long, SubscriptionAccumulator> subscriptions = new LinkedHashMap<>();

            while (rs.next()) {
                Long subscriptionId = rs.getLong("subscription_id");
                SubscriptionAccumulator accumulator = subscriptions.get(subscriptionId);
                if (accumulator == null) {
                    accumulator = new SubscriptionAccumulator(
                            subscriptionId,
                            rs.getLong("chat_id"),
                            rs.getLong("link_id"),
                            rs.getString("url"),
                            rs.getObject("last_updated_at", OffsetDateTime.class).toInstant());
                    subscriptions.put(subscriptionId, accumulator);
                }

                Long tagId = rs.getObject("tag_id", Long.class);
                if (tagId != null) {
                    accumulator.tags().add(new Tag(tagId, rs.getString("tag_name")));
                }
            }

            return subscriptions.values().stream()
                .map(SubscriptionAccumulator::toSubscription)
                .toList();
        });
    }

    private record SubscriptionAccumulator(
            Long subscriptionId,
            Long chatId,
            Long linkId,
            String url,
            Instant lastUpdatedAt,
            Set<Tag> tags) {

        private SubscriptionAccumulator(Long subscriptionId, Long chatId, Long linkId, String url, Instant lastUpdatedAt) {
            this(subscriptionId, chatId, linkId, url, lastUpdatedAt, new HashSet<>());
        }

        private Subscription toSubscription() {
            return new Subscription(
                    subscriptionId,
                    new TelegramChat(chatId),
                    new Link(linkId, url, lastUpdatedAt),
                    tags);
        }
    }

}
