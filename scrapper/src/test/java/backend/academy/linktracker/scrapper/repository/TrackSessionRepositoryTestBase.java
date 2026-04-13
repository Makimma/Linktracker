package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.entities.TrackSession;
import backend.academy.linktracker.scrapper.entities.TrackStep;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

public abstract class TrackSessionRepositoryTestBase extends IntegrationRepositoryTestBase {

    @Autowired
    protected TrackSessionRepository trackSessionRepository;

    @Autowired
    protected TelegramChatRepository telegramChatRepository;

    @Test
    void save_whenSessionDoesNotExist_thenInsertSession() {
        telegramChatRepository.save(new TelegramChat(1L));

        TrackSession saved = trackSessionRepository.save(new TrackSession(1L, TrackStep.WAITING_LINK, null));

        assertThat(saved.getChatId()).isEqualTo(1L);
        assertThat(saved.getStep()).isEqualTo(TrackStep.WAITING_LINK);
        assertThat(saved.getLinkUrl()).isNull();
    }

    @Test
    void save_whenSessionExists_thenUpdateSession() {
        telegramChatRepository.save(new TelegramChat(1L));
        trackSessionRepository.save(new TrackSession(1L, TrackStep.WAITING_LINK, null));

        TrackSession saved =
                trackSessionRepository.save(new TrackSession(1L, TrackStep.WAITING_TAGS, "https://example.com"));

        assertThat(saved.getChatId()).isEqualTo(1L);
        assertThat(saved.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
        assertThat(saved.getLinkUrl()).isEqualTo("https://example.com");
        assertThat(trackSessionRepository.findByChatId(1L)).isPresent().get().satisfies(session -> {
            assertThat(session.getStep()).isEqualTo(TrackStep.WAITING_TAGS);
            assertThat(session.getLinkUrl()).isEqualTo("https://example.com");
        });
    }

    @Test
    void existsByChatId_whenSessionExists_thenReturnTrue() {
        telegramChatRepository.save(new TelegramChat(1L));
        trackSessionRepository.save(new TrackSession(1L, TrackStep.WAITING_LINK, null));

        assertThat(trackSessionRepository.existsByChatId(1L)).isTrue();
        assertThat(trackSessionRepository.existsByChatId(2L)).isFalse();
    }

    @Test
    @Transactional
    void deleteByChatId_whenSessionExists_thenRemoveSession() {
        telegramChatRepository.save(new TelegramChat(1L));
        trackSessionRepository.save(new TrackSession(1L, TrackStep.WAITING_LINK, null));

        trackSessionRepository.deleteByChatId(1L);

        assertThat(trackSessionRepository.findByChatId(1L)).isEmpty();
        assertThat(trackSessionRepository.existsByChatId(1L)).isFalse();
    }
}
