package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface JpaTrackSessionStorageRepository extends JpaRepository<TrackSession, Long> {

    Optional<TrackSession> findByChatId(Long chatId);

    boolean existsByChatId(Long chatId);

    @Modifying
    @Transactional
    void deleteByChatId(Long chatId);
}
