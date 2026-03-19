package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class StartCommandTest {

    private static final Long CHAT_ID = 101L;

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final ScrapperClient scrapperClient = Mockito.mock(ScrapperClient.class);
    private final StartCommand command = new StartCommand(telegramClient, scrapperClient);

    @Test
    void handle_whenChatIsRegistered_thenSendsWelcomeMessage() {
        command.handle(commandContext());

        verify(scrapperClient).createChat(CHAT_ID);
        assertThat(captureSentMessage())
                .isEqualTo("Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды");
    }

    @Test
    void handle_whenChatAlreadyExists_thenSendsAlreadyRegisteredMessage() {
        doThrow(new AlreadyExistsException("Chat already exists"))
                .when(scrapperClient)
                .createChat(anyLong());

        command.handle(commandContext());

        verify(scrapperClient).createChat(CHAT_ID);
        assertThat(captureSentMessage())
                .isEqualTo("Вы уже зарегистрированы. Используйте /help, чтобы посмотреть доступные команды.");
    }

    @Test
    void handle_whenScrapperReturnsError_thenSendsFailureMessage() {
        doThrow(new RequestException("Failed to create chat in scrapper"))
                .when(scrapperClient)
                .createChat(anyLong());

        command.handle(commandContext());

        verify(scrapperClient).createChat(CHAT_ID);
        assertThat(captureSentMessage()).isEqualTo("Не получилось зарегистрировать чат, попробуйте позже");
    }

    private CommandContext commandContext() {
        return new CommandContext(CHAT_ID, "");
    }

    private String captureSentMessage() {
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(CHAT_ID), messageCaptor.capture());
        return messageCaptor.getValue();
    }
}
