package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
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

    public TrackSession getSession(Long chatId) {
        return findByChatId(chatId).orElseThrow(() -> new NotFoundException("Track session doesn't exist"));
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
        session.setLinkUrl(link);
        session.setStep(TrackStep.WAITING_TAGS);
        return trackSessionRepository.save(session);
    }

    public void deleteSession(Long chatId) {
        trackSessionRepository.deleteByChatId(chatId);
    }

    public void cancel(Long chatId) {
        deleteSession(chatId);
    }

    public void finish(Long chatId) {
        deleteSession(chatId);
    }
}
