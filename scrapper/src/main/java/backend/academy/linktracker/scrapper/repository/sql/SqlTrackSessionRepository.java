package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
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
public class SqlTrackSessionRepository implements TrackSessionRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public TrackSession save(TrackSession session) {
        String sql = """
            insert into track_session(chat_id, step, link_url)
            values (:chatId, :step, :linkUrl)
            on conflict (chat_id) do update
            set step = excluded.step,
                link_url = excluded.link_url
            returning chat_id, step, link_url
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("chatId", session.getChatId())
                .addValue("step", session.getStep().name())
                .addValue("linkUrl", session.getLinkUrl());

        return jdbcTemplate.queryForObject(
                sql,
                params,
                (rs, rowNum) -> new TrackSession(
                        rs.getLong("chat_id"), TrackStep.valueOf(rs.getString("step")), rs.getString("link_url")));
    }

    @Override
    public Optional<TrackSession> findByChatId(Long chatId) {
        String sql = """
            select chat_id, step, link_url
            from track_session
            where chat_id = :chatId
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("chatId", chatId);

        return jdbcTemplate
                .query(
                        sql,
                        params,
                        (rs, rowNum) -> new TrackSession(
                                rs.getLong("chat_id"),
                                TrackStep.valueOf(rs.getString("step")),
                                rs.getString("link_url")))
                .stream()
                .findFirst();
    }

    @Override
    public boolean existsByChatId(Long chatId) {
        String sql = """
            select exists(
                select 1
                from track_session
                where chat_id = :chatId
            )
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("chatId", chatId);

        Boolean exists = jdbcTemplate.queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    @Transactional
    public void deleteByChatId(Long chatId) {
        String sql = """
            delete from track_session
            where chat_id = :chatId
            """;

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("chatId", chatId);

        jdbcTemplate.update(sql, params);
    }
}
