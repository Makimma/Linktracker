package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaTrackSessionStorageRepository extends JpaRepository<TrackSession, Long> {

    Optional<TrackSession> findByChatId(Long chatId);

    boolean existsByChatId(Long chatId);

    void deleteByChatId(Long chatId);
}
