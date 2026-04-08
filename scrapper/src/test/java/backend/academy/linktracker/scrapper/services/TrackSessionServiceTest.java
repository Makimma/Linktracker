package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TrackSessionRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class TrackSessionServiceTest {

    private static final Long CHAT_ID = 1L;

    private final TrackSessionRepository trackSessionRepository = Mockito.mock(TrackSessionRepository.class);
    private final TelegramChatService telegramChatService = Mockito.mock(TelegramChatService.class);
    private final TrackSessionService service = new TrackSessionService(trackSessionRepository, telegramChatService);

    @Test
    void start_createsNewWaitingLinkSession() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        when(trackSessionRepository.save(Mockito.any(TrackSession.class))).thenReturn(session);

        TrackSession result = service.start(CHAT_ID);

        assertThat(result.getChatId()).isEqualTo(CHAT_ID);
        assertThat(result.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(result.getLinkUrl()).isNull();
        verify(telegramChatService).ensureExists(CHAT_ID);
    }

    @Test
    void start_whenRepositoryReportsMissingChat_thenThrowsNotFound() {
        when(trackSessionRepository.save(Mockito.any(TrackSession.class)))
                .thenThrow(new DataIntegrityViolationException("fk_track_session_chat"));

        assertThatThrownBy(() -> service.start(CHAT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist: chatId=" + CHAT_ID);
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
        verify(telegramChatService).ensureExists(CHAT_ID);
        verify(trackSessionRepository).save(session);
    }

    @Test
    void saveLink_whenRepositoryReportsMissingChat_thenThrowsNotFound() {
        when(trackSessionRepository.findByChatId(CHAT_ID)).thenReturn(Optional.empty());
        when(trackSessionRepository.save(Mockito.any(TrackSession.class)))
                .thenThrow(new DataIntegrityViolationException("fk_track_session_chat"));

        assertThatThrownBy(() -> service.saveLink(CHAT_ID, "https://github.com/user/repo"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist: chatId=" + CHAT_ID);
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
