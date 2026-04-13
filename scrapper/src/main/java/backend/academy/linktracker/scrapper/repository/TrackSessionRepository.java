package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import java.util.Optional;

public interface TrackSessionRepository {

    TrackSession save(TrackSession session);

    Optional<TrackSession> findByChatId(Long chatId);

    boolean existsByChatId(Long chatId);

    void deleteByChatId(Long chatId);
}
