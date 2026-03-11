package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.repository.TrackSessionRepository;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import java.util.Optional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TrackSessionService {

    private final TrackSessionRepository trackSessionRepository;

    public TrackSession start(Long chatId) {
        return trackSessionRepository.save(new TrackSession(chatId, TrackStep.WAITING_LINK, null));
    }

    public Optional<TrackSession> findByChatId(Long chatId) {
        return trackSessionRepository.findByChatId(chatId);
    }

    public boolean exists(Long chatId) {
        return trackSessionRepository.existsByChatId(chatId);
    }

    public TrackSession save(TrackSession session) {
        return trackSessionRepository.save(session);
    }

    public TrackSession saveLink(Long chatId, String link) {
        TrackSession session = trackSessionRepository
                .findByChatId(chatId)
                .orElse(new TrackSession(chatId, TrackStep.WAITING_LINK, null));
        session.setLink(link);
        session.setStep(TrackStep.WAITING_TAGS);
        return trackSessionRepository.save(session);
    }

    public void cancel(Long chatId) {
        trackSessionRepository.deleteByChatId(chatId);
    }

    public void finish(Long chatId) {
        trackSessionRepository.deleteByChatId(chatId);
    }
}
