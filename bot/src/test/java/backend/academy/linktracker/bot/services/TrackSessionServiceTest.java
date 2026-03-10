package backend.academy.linktracker.bot.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.repository.TrackSessionRepository;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TrackSessionServiceTest {

    private static final Long CHAT_ID = 101L;

    private final TrackSessionRepository trackSessionRepository = Mockito.mock(TrackSessionRepository.class);
    private final TrackSessionService service = new TrackSessionService(trackSessionRepository);

    @Test
    void start_createsWaitingLinkSession() {
        TrackSession storedSession = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.save(any(TrackSession.class))).thenReturn(storedSession);

        TrackSession result = service.start(CHAT_ID);

        verify(trackSessionRepository).save(any(TrackSession.class));
        assertThat(result.getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLink()).isNull();
    }

    @Test
    void findByChatId_delegatesToRepository() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.of(session));

        Optional<TrackSession> result = service.findByChatId(CHAT_ID);

        verify(trackSessionRepository).findByChatId(CHAT_ID);
        assertThat(result).contains(session);
    }

    @Test
    void exists_delegatesToRepository() {
        when(trackSessionRepository.existsByChatId(CHAT_ID)).thenReturn(true);

        boolean result = service.exists(CHAT_ID);

        verify(trackSessionRepository).existsByChatId(CHAT_ID);
        assertThat(result).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.save(session)).thenReturn(session);

        TrackSession result = service.save(session);

        verify(trackSessionRepository).save(session);
        assertThat(result).isSameAs(session);
    }

    @Test
    void saveLink_updatesExistingSessionAndMovesToWaitingTags() {
        TrackSession existingSession = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.of(existingSession));
        when(trackSessionRepository.save(existingSession)).thenReturn(existingSession);

        TrackSession result = service.saveLink(CHAT_ID, "https://github.com/user/repo");

        verify(trackSessionRepository).findByChatId(CHAT_ID);
        verify(trackSessionRepository).save(existingSession);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
        assertThat(result.getLink()).isEqualTo("https://github.com/user/repo");
    }

    @Test
    void saveLink_createsSessionWhenMissing() {
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.empty());
        when(trackSessionRepository.save(any(TrackSession.class)))
            .thenAnswer(invocation -> invocation.getArgument(0, TrackSession.class));

        TrackSession result = service.saveLink(CHAT_ID, "https://github.com/user/repo");

        verify(trackSessionRepository).findByChatId(CHAT_ID);
        verify(trackSessionRepository).save(any(TrackSession.class));
        assertThat(result.getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
        assertThat(result.getLink()).isEqualTo("https://github.com/user/repo");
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
