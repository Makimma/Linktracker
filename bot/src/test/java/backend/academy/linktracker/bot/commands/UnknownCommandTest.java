package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.clients.TelegramClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class UnknownCommandTest {

    @Test
    void handle_whenCalled_thenSendsFallbackMessageToChat() {
        TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
        UnknownCommand command = new UnknownCommand(telegramClient);

        command.handle(new CommandContext(202L, "ignored"));

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(202L), messageCaptor.capture());
        assertThat(messageCaptor.getValue())
                .isEqualTo("Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд");
    }
}
