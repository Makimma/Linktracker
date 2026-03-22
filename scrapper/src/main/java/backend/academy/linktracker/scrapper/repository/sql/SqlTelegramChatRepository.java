package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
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
public class SqlTelegramChatRepository implements TelegramChatRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public TelegramChat save(TelegramChat chat) {
        String sql = """
            insert into telegram_chat(chat_id)
            values (:chatId)
            on conflict (chat_id) do update set chat_id = excluded.chat_id
            returning chat_id
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("chatId", chat.getChatId());

        Long chatId = jdbcTemplate.queryForObject(sql, params, Long.class);
        return new TelegramChat(chatId);
    }

    @Override
    public Optional<TelegramChat> findById(Long chatId) {
        String sql = """
            select chat_id
            from telegram_chat
            where chat_id = :chatId
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("chatId", chatId);

        return jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new TelegramChat(rs.getLong("chat_id")))
            .stream()
            .findFirst();
    }

    @Override
    public boolean existsById(Long chatId) {
        String sql = """
            select exists(
                select 1
                from telegram_chat
                where chat_id = :chatId)
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("chatId", chatId);

        Boolean exists = jdbcTemplate.queryForObject(sql, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    @Transactional
    public void deleteById(Long chatId) {
        String sql = """
            delete from telegram_chat
            where chat_id = :chatId
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("chatId", chatId);

        jdbcTemplate.update(sql, params);
    }
}
