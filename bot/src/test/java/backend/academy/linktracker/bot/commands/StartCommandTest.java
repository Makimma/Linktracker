package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.updates.TelegramClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class StartCommandTest {

    @Test
    void sendsWelcomeMessageToChat() {
        TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
        StartCommand command = new StartCommand(telegramClient);

        command.handle(new CommandContext(101L, ""));

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(101L), messageCaptor.capture());
        assertThat(messageCaptor.getValue()).isNotBlank().contains("/help");
    }
}
