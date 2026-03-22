package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class TelegramChatRepositoryTestBase extends IntegrationRepositoryTestBase {

    @Autowired
    protected TelegramChatRepository telegramChatRepository;

    @Test
    void save_whenChatDoesNotExist_thenInsertChat() {
        TelegramChat saved = telegramChatRepository.save(new TelegramChat(1L));

        assertThat(saved.getChatId()).isEqualTo(1L);
        assertThat(telegramChatRepository.findById(1L))
                .isPresent()
                .get()
                .satisfies(chat -> assertThat(chat.getChatId()).isEqualTo(1L));
    }

    @Test
    void existsById_whenChatExists_thenReturnTrue() {
        telegramChatRepository.save(new TelegramChat(1L));

        assertThat(telegramChatRepository.existsById(1L)).isTrue();
        assertThat(telegramChatRepository.existsById(2L)).isFalse();
    }

    @Test
    void deleteById_whenChatExists_thenRemoveChat() {
        telegramChatRepository.save(new TelegramChat(1L));

        telegramChatRepository.deleteById(1L);

        assertThat(telegramChatRepository.findById(1L)).isEmpty();
        assertThat(telegramChatRepository.existsById(1L)).isFalse();
    }
}
