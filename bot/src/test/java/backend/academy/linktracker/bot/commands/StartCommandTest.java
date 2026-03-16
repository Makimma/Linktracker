package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class StartCommandTest {

    private static final Long CHAT_ID = 101L;

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final ScrapperRestClient scrapperRestClient = Mockito.mock(ScrapperRestClient.class);
    private final StartCommand command = new StartCommand(telegramClient, scrapperRestClient);

    @Test
    void handle_whenChatIsRegistered_thenSendsWelcomeMessage() {
        command.handle(commandContext());

        verify(scrapperRestClient).createChat(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank().contains("/help");
    }

    @Test
    void handle_whenChatAlreadyExists_thenSendsAlreadyRegisteredMessage() {
        doThrow(new AlreadyExistsException("Chat already exists"))
                .when(scrapperRestClient)
                .createChat(anyLong());

        command.handle(commandContext());

        verify(scrapperRestClient).createChat(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank().contains("/help");
    }

    @Test
    void handle_whenScrapperReturnsError_thenSendsFailureMessage() {
        doThrow(new RequestException("Failed to create chat in scrapper"))
                .when(scrapperRestClient)
                .createChat(anyLong());

        command.handle(commandContext());

        verify(scrapperRestClient).createChat(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank().doesNotContain("/help");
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
