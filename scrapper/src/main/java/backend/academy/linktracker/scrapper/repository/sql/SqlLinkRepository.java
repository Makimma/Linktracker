package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "sql", matchIfMissing = true)
public class SqlLinkRepository implements LinkRepository {

    private static final String LINK_SELECT = """
            select id, url, last_updated_at
            from link
            """;

    private static final String LINK_RETURNING = """
            returning id, url, last_updated_at
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    public Link save(Link link) {
        if (link.getId() == null) {
            return insert(link);
        }
        return update(link);
    }

    @Override
    public Link getOrCreate(Link link) {
        String sql = """
            insert into link(url, last_updated_at)
            values (:url, :lastUpdatedAt)
            on conflict (url) do update
            set url = excluded.url
            returning id, url, last_updated_at
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url", link.getUrl())
                .addValue("lastUpdatedAt", toOffsetDateTime(link.getLastUpdatedAt()));

        return jdbcTemplate.queryForObject(
                sql,
                params,
                (rs, rowNum) -> mapLink(
                        rs.getLong("id"),
                        rs.getString("url"),
                        rs.getObject("last_updated_at", OffsetDateTime.class).toInstant()));
    }

    @Override
    public Optional<Link> findById(Long id) {
        String sql = LINK_SELECT + """
                where id = :id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);

        return jdbcTemplate
                .query(sql, params, (rs, rowNum) -> mapLink(rs))
                .stream()
                .findFirst();
    }

    @Override
    public Optional<Link> findByUrl(String url) {
        String sql = LINK_SELECT + """
                where url = :url
                """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("url", url);

        return jdbcTemplate
                .query(sql, params, (rs, rowNum) -> mapLink(rs))
                .stream()
                .findFirst();
    }

    @Override
    public boolean existsByUrl(String url) {
        String sql = """
            select exists(
                select 1
                from link
                where url = :url
            )
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("url", url);

        Boolean exists = jdbcTemplate.queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void deleteById(Long id) {
        String sql = """
            delete from link
            where id = :id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
        jdbcTemplate.update(sql, params);
    }

    @Override
    public void deleteAllByIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        String sql = """
            delete from link
            where id in (:ids)
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("ids", ids);

        jdbcTemplate.update(sql, params);
    }

    @Override
    public List<Link> findAll() {
        String sql = LINK_SELECT + """
                order by id
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapLink(rs));
    }

    @Override
    public List<Link> findPageAfterId(int limit, Long lastSeenId) {
        String sql;
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit);

        if (lastSeenId == null) {
            sql = LINK_SELECT + """
                    order by id
                    limit :limit
                    """;
        } else {
            sql = LINK_SELECT + """
                    where id > :lastSeenId
                    order by id
                    limit :limit
                    """;
            params.addValue("lastSeenId", lastSeenId);
        }

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> mapLink(rs));
    }

    private Link insert(Link link) {
        String sql = """
            insert into link(url, last_updated_at)
            values (:url, :lastUpdatedAt)
            """ + LINK_RETURNING;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url", link.getUrl())
                .addValue("lastUpdatedAt", toOffsetDateTime(link.getLastUpdatedAt()));

        return jdbcTemplate.queryForObject(sql, params, (rs, rowNum) -> mapLink(rs));
    }

    private Link update(Link link) {
        String sql = """
            update link
            set url = :url,
                last_updated_at = :lastUpdatedAt
            where id = :id
            """ + LINK_RETURNING;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", link.getId())
                .addValue("url", link.getUrl())
                .addValue("lastUpdatedAt", toOffsetDateTime(link.getLastUpdatedAt()));

        return jdbcTemplate.queryForObject(sql, params, (rs, rowNum) -> mapLink(rs));
    }

    private Link mapLink(Long id, String url, Instant lastUpdatedAt) {
        return new Link(id, url, lastUpdatedAt);
    }

    private Link mapLink(java.sql.ResultSet rs) throws java.sql.SQLException {
        return mapLink(
                rs.getLong("id"),
                rs.getString("url"),
                rs.getObject("last_updated_at", OffsetDateTime.class).toInstant());
    }

    private OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
