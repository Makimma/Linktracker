package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrmTrackSessionRepository implements TrackSessionRepository {

    private final JpaTrackSessionStorageRepository jpaTrackSessionStorageRepository;

    @Override
    @Transactional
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
    @Transactional
    public void deleteByChatId(Long chatId) {
        jpaTrackSessionStorageRepository.deleteByChatId(chatId);
    }
}
