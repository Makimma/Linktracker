package backend.academy.linktracker.bot.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TrackSessionServiceTest {

    private static final Long CHAT_ID = 101L;

    private final ScrapperClient scrapperClient = Mockito.mock(ScrapperClient.class);
    private final TrackSessionService service = new TrackSessionService(scrapperClient);

    @Test
    void start_createsWaitingLinkSession() {
        TrackSession storedSession = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(scrapperClient.startTrackSession(CHAT_ID)).thenReturn(storedSession);

        TrackSession result = service.start(CHAT_ID);

        verify(scrapperClient).startTrackSession(CHAT_ID);
        assertThat(result.getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLink()).isNull();
    }

    @Test
    void findByChatId_delegatesToRepository() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(scrapperClient.getTrackSession(CHAT_ID)).thenReturn(session);

        Optional<TrackSession> result = service.findByChatId(CHAT_ID);

        verify(scrapperClient).getTrackSession(CHAT_ID);
        assertThat(result).contains(session);
    }

    @Test
    void findByChatId_whenSessionMissing_thenReturnsEmpty() {
        when(scrapperClient.getTrackSession(CHAT_ID)).thenThrow(new NotFoundException("Track session doesn't exist"));

        Optional<TrackSession> result = service.findByChatId(CHAT_ID);

        verify(scrapperClient).getTrackSession(CHAT_ID);
        assertThat(result).isEmpty();
    }

    @Test
    void exists_delegatesToClient() {
        when(scrapperClient.trackSessionExists(CHAT_ID)).thenReturn(true);

        boolean result = service.exists(CHAT_ID);

        verify(scrapperClient).trackSessionExists(CHAT_ID);
        assertThat(result).isTrue();
    }

    @Test
    void saveLink_delegatesToClient() {
        TrackSession existingSession =
                new TrackSession(CHAT_ID, TrackStep.WAITING_TAGS, "https://github.com/user/repo");
        when(scrapperClient.saveTrackSessionLink(CHAT_ID, "https://github.com/user/repo"))
                .thenReturn(existingSession);

        TrackSession result = service.saveLink(CHAT_ID, "https://github.com/user/repo");

        verify(scrapperClient).saveTrackSessionLink(CHAT_ID, "https://github.com/user/repo");
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
        assertThat(result.getLink()).isEqualTo("https://github.com/user/repo");
    }

    @Test
    void cancel_deletesSessionByChatId() {
        service.cancel(CHAT_ID);

        verify(scrapperClient).deleteTrackSession(CHAT_ID);
    }

    @Test
    void finish_deletesSessionByChatId() {
        service.finish(CHAT_ID);

        verify(scrapperClient).deleteTrackSession(CHAT_ID);
    }
}
