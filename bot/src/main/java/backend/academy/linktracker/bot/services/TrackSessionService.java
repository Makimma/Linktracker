package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.state.TrackSession;
import java.util.Optional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TrackSessionService {

    private final ScrapperClient scrapperClient;

    public TrackSession start(Long chatId) {
        return scrapperClient.startTrackSession(chatId);
    }

    public Optional<TrackSession> findByChatId(Long chatId) {
        try {
            return Optional.of(scrapperClient.getTrackSession(chatId));
        } catch (NotFoundException ex) {
            return Optional.empty();
        }
    }

    public boolean exists(Long chatId) {
        return scrapperClient.trackSessionExists(chatId);
    }

    public TrackSession saveLink(Long chatId, String link) {
        return scrapperClient.saveTrackSessionLink(chatId, link);
    }

    public void cancel(Long chatId) {
        scrapperClient.deleteTrackSession(chatId);
    }

    public void finish(Long chatId) {
        scrapperClient.deleteTrackSession(chatId);
    }
}
