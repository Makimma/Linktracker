package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TelegramChatServiceTest {

    private static final Long CHAT_ID = 1L;

    private final TelegramChatRepository telegramChatRepository = Mockito.mock(TelegramChatRepository.class);
    private final TelegramChatService service = new TelegramChatService(telegramChatRepository);

    @Test
    void createChat_whenChatIsNew_thenStoresChat() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(false);

        service.createChat(CHAT_ID);

        verify(telegramChatRepository).save(argThat(chat -> chat.getChatId().equals(CHAT_ID)));
    }

    @Test
    void createChat_whenChatAlreadyExists_thenThrowsAlreadyExistsException() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.createChat(CHAT_ID))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Chat already exists: chatId=" + CHAT_ID);
    }

    @Test
    void exists_delegatesToRepository() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(true);

        boolean result = service.exists(CHAT_ID);

        assertThat(result).isTrue();
        verify(telegramChatRepository).existsById(CHAT_ID);
    }

    @Test
    void deleteChat_whenChatExists_thenDeletesChat() {
        service.deleteChat(CHAT_ID);

        verify(telegramChatRepository).deleteById(CHAT_ID);
    }

    @Test
    void ensureExists_whenChatDoesNotExist_thenThrowsNotFoundException() {
        when(telegramChatRepository.existsById(CHAT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.ensureExists(CHAT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist: chatId=" + CHAT_ID);
    }
}
