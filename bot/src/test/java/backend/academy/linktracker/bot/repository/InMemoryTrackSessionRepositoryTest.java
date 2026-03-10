package backend.academy.linktracker.bot.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import org.junit.jupiter.api.Test;

class InMemoryTrackSessionRepositoryTest {

    private static final Long CHAT_ID = 101L;

    private final InMemoryTrackSessionRepository repository = new InMemoryTrackSessionRepository();

    @Test
    void saveAndFindByChatId_returnsStoredSession() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);

        TrackSession saved = repository.save(session);

        assertThat(saved).isSameAs(session);
        assertThat(repository.findByChatId(CHAT_ID)).contains(session);
    }

    @Test
    void existsByChatId_returnsTrueOnlyForStoredSession() {
        repository.save(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null));

        assertThat(repository.existsByChatId(CHAT_ID)).isTrue();
        assertThat(repository.existsByChatId(999L)).isFalse();
    }

    @Test
    void save_overwritesSessionWithSameChatId() {
        TrackSession first = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        TrackSession second = new TrackSession(CHAT_ID, TrackStep.WAITING_TAGS, "https://github.com/user/repo");

        repository.save(first);
        repository.save(second);

        assertThat(repository.findByChatId(CHAT_ID)).contains(second);
    }

    @Test
    void deleteByChatId_removesStoredSession() {
        TrackSession session = new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null);
        repository.save(session);

        repository.deleteByChatId(CHAT_ID);

        assertThat(repository.findByChatId(CHAT_ID)).isEmpty();
        assertThat(repository.existsByChatId(CHAT_ID)).isFalse();
    }
}
