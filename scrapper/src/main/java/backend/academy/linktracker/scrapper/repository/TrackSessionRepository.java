package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import java.util.Optional;

public interface TrackSessionRepository {

    Optional<TrackSession> findByChatId(Long chatId);

    TrackSession save(TrackSession session);

    boolean existsByChatId(Long chatId);

    void deleteByChatId(Long chatId);
}
