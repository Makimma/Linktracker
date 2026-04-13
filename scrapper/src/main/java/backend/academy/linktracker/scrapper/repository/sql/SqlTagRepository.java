package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "sql", matchIfMissing = true)
public class SqlTagRepository implements TagRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    public Tag save(Tag tag) {
        String sql = """
            insert into tag(name)
            values (:name)
            on conflict (name) do update set name = excluded.name
            returning id, name
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("name", tag.getName());

        return jdbcTemplate.queryForObject(
                sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public List<Tag> saveAll(List<Tag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        List<String> names = tags.stream().map(Tag::getName).toList();
        String valuesClause = IntStream.range(0, names.size())
                .mapToObj(index -> "(:name" + index + ", " + index + ")")
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = """
            with input(name, ord) as (
                values
            """ + valuesClause + """

            ),
            upserted as (
                insert into tag(name)
                select distinct name
                from input
                on conflict (name) do update set name = excluded.name
                returning id, name
            )
            select u.id, u.name
            from upserted u
            join input i on i.name = u.name
            order by i.ord
            """;

        MapSqlParameterSource params = new MapSqlParameterSource();
        for (int index = 0; index < names.size(); index++) {
            params.addValue("name" + index, names.get(index));
        }

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public Optional<Tag> findById(Long id) {
        String sql = """
            select id, name
            from tag
            where id = :id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name"))).stream()
                .findFirst();
    }

    @Override
    public Optional<Tag> findByName(String name) {
        String sql = """
            select id, name
            from tag
            where name = :name
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("name", name);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name"))).stream()
                .findFirst();
    }

    @Override
    public List<Tag> findAllByNameIn(List<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        String sql = """
            select id, name
            from tag
            where name in (:names)
            order by id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("names", names);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public boolean existsByName(String name) {
        String sql = """
            select exists(
                select 1
                from tag
                where name = :name
            )
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("name", name);

        Boolean exists = jdbcTemplate.queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void deleteById(Long id) {
        String sql = """
            delete from tag
            where id = :id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);

        jdbcTemplate.update(sql, params);
    }

    @Override
    public List<Tag> findAll() {
        String sql = """
            select id, name
            from tag
            order by id
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name")));
    }

    @Override
    public List<Tag> findPage(int limit, long offset) {
        String sql = """
            select id, name
            from tag
            order by id
            limit :limit offset :offset
            """;

        MapSqlParameterSource params =
                new MapSqlParameterSource().addValue("limit", limit).addValue("offset", offset);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new Tag(rs.getLong("id"), rs.getString("name")));
    }
}
