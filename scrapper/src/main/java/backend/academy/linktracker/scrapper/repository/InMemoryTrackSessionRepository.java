package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class InMemoryTrackSessionRepository implements TrackSessionRepository {

    private final Map<Long, TrackSession> sessionsByChatId = new ConcurrentHashMap<>();

    @Override
    public Optional<TrackSession> findByChatId(Long chatId) {
        return Optional.ofNullable(sessionsByChatId.get(chatId));
    }

    @Override
    public TrackSession save(TrackSession session) {
        sessionsByChatId.put(session.getChatId(), session);
        return session;
    }

    @Override
    public boolean existsByChatId(Long chatId) {
        return sessionsByChatId.containsKey(chatId);
    }

    @Override
    public void deleteByChatId(Long chatId) {
        sessionsByChatId.remove(chatId);
    }
}
