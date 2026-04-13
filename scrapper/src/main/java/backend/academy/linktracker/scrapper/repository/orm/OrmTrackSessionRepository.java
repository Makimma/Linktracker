package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class OrmTrackSessionRepository implements TrackSessionRepository {

    private final JpaTrackSessionStorageRepository jpaTrackSessionStorageRepository;

    @Override
    public TrackSession save(TrackSession session) {
        return jpaTrackSessionStorageRepository.save(session);
    }

    @Override
    public Optional<TrackSession> findByChatId(Long chatId) {
        return jpaTrackSessionStorageRepository.findByChatId(chatId);
    }

    @Override
    public boolean existsByChatId(Long chatId) {
        return jpaTrackSessionStorageRepository.existsByChatId(chatId);
    }

    @Override
    public void deleteByChatId(Long chatId) {
        jpaTrackSessionStorageRepository.deleteByChatId(chatId);
    }
}
