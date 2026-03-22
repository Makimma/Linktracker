package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TrackSessionServiceTest {

    private static final Long CHAT_ID = 1L;

    private final TrackSessionRepository trackSessionRepository = Mockito.mock(TrackSessionRepository.class);
    private final TrackSessionService service = new TrackSessionService(trackSessionRepository);

    @Test
    void start_createsNewWaitingLinkSession() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.save(Mockito.any(TrackSession.class))).thenReturn(session);

        TrackSession result = service.start(CHAT_ID);

        assertThat(result.getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLinkUrl()).isNull();
    }

    @Test
    void findByChatId_delegatesToRepository() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.of(session));

        Optional<TrackSession> result = service.findByChatId(CHAT_ID);

        assertThat(result).contains(session);
    }

    @Test
    void exists_delegatesToRepository() {
        when(trackSessionRepository.existsByChatId(CHAT_ID)).thenReturn(true);

        boolean result = service.exists(CHAT_ID);

        assertThat(result).isTrue();
        verify(trackSessionRepository).existsByChatId(CHAT_ID);
    }

    @Test
    void saveLink_whenSessionExists_thenMovesToWaitingTags() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.of(session));
        when(trackSessionRepository.save(session)).thenReturn(session);

        TrackSession result = service.saveLink(CHAT_ID, "https://github.com/user/repo");

        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
        assertThat(result.getLinkUrl()).isEqualTo("https://github.com/user/repo");
        verify(trackSessionRepository).save(session);
    }

    @Test
    void cancel_deletesSessionByChatId() {
        service.cancel(CHAT_ID);

        verify(trackSessionRepository).deleteByChatId(CHAT_ID);
    }

    @Test
    void finish_deletesSessionByChatId() {
        service.finish(CHAT_ID);

        verify(trackSessionRepository).deleteByChatId(CHAT_ID);
    }
}
