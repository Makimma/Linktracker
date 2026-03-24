package backend.academy.linktracker.bot.services;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import backend.academy.linktracker.bot.clients.TelegramClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class BotUpdatesServiceTest {

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final BotUpdatesService botUpdatesService = new BotUpdatesService(telegramClient);

    @Test
    void sendMessages_whenMultipleChatIdsProvided_thenSendMessageToEachChat() {
        String url = "https://example.com";
        String description = "updated";
        String message = "Обновление: https://example.com updated";
        List<Long> tgChatIds = List.of(1L, 2L, 3L);

        botUpdatesService.sendMessages(1L, url, description, tgChatIds);

        verify(telegramClient).sendMessage(1L, message);
        verify(telegramClient).sendMessage(2L, message);
        verify(telegramClient).sendMessage(3L, message);
        verifyNoMoreInteractions(telegramClient);
    }
}
