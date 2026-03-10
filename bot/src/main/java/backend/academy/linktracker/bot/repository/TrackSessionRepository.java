package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.state.TrackSession;
import java.util.Optional;

public interface TrackSessionRepository {

    Optional<TrackSession> findByChatId(Long chatId);

    TrackSession save(TrackSession session);

    boolean existsByChatId(Long chatId);

    void deleteByChatId(Long chatId);
}
