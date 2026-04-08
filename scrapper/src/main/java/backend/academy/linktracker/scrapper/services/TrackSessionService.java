package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrackSessionService {

    private final TrackSessionRepository trackSessionRepository;
    private final TelegramChatService telegramChatService;

    @Transactional
    public TrackSession start(Long chatId) {
        telegramChatService.ensureExists(chatId);
        try {
            return trackSessionRepository.save(new TrackSession(chatId, TrackStep.WAITING_LINK, null));
        } catch (DataIntegrityViolationException ex) {
            throw new NotFoundException("Chat doesn't exist: chatId=" + chatId);
        }
    }

    public Optional<TrackSession> findByChatId(Long chatId) {
        return trackSessionRepository.findByChatId(chatId);
    }

    public TrackSession getSession(Long chatId) {
        return findByChatId(chatId)
                .orElseThrow(() -> new NotFoundException("Track session doesn't exist: chatId=" + chatId));
    }

    public boolean exists(Long chatId) {
        return trackSessionRepository.existsByChatId(chatId);
    }

    @Transactional
    public TrackSession save(TrackSession session) {
        return trackSessionRepository.save(session);
    }

    @Transactional
    public TrackSession saveLink(Long chatId, String link) {
        telegramChatService.ensureExists(chatId);

        try {
            TrackSession session = trackSessionRepository
                    .findByChatId(chatId)
                    .orElse(new TrackSession(chatId, TrackStep.WAITING_LINK, null));
            session.setLinkUrl(link);
            session.setStep(TrackStep.WAITING_TAGS);
            return trackSessionRepository.save(session);
        } catch (DataIntegrityViolationException ex) {
            throw new NotFoundException("Chat doesn't exist: chatId=" + chatId);
        }
    }

    @Transactional
    public void deleteSession(Long chatId) {
        trackSessionRepository.deleteByChatId(chatId);
    }

    @Transactional
    public void cancel(Long chatId) {
        deleteSession(chatId);
    }

    @Transactional
    public void finish(Long chatId) {
        deleteSession(chatId);
    }
}
