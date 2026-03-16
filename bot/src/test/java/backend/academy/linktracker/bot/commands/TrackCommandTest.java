package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.services.TrackSessionService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class TrackCommandTest {

    private static final Long CHAT_ID = 101L;

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final ScrapperRestClient scrapperRestClient = Mockito.mock(ScrapperRestClient.class);
    private final TrackSessionService trackSessionService = Mockito.mock(TrackSessionService.class);
    private final TrackCommand command = new TrackCommand(telegramClient, trackSessionService, scrapperRestClient);

    @Test
    void handle_whenChatExists_thenStartsSessionAndRequestsLink() {
        when(scrapperRestClient.chatExists(CHAT_ID)).thenReturn(true);

        command.handle(commandContext());

        verify(scrapperRestClient).chatExists(CHAT_ID);
        verify(trackSessionService).start(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenChatDoesNotExist_thenAsksToUseStartFirst() {
        when(scrapperRestClient.chatExists(CHAT_ID)).thenReturn(false);

        command.handle(commandContext());

        verify(scrapperRestClient).chatExists(CHAT_ID);
        verify(trackSessionService, never()).start(anyLong());
        assertThat(captureSentMessage()).isNotBlank().contains("/start");
    }

    @Test
    void handle_whenChatCheckFails_thenSendsErrorMessage() {
        doThrow(new RequestException("Failed to check chat in scrapper"))
                .when(scrapperRestClient)
                .chatExists(CHAT_ID);

        command.handle(commandContext());

        verify(scrapperRestClient).chatExists(CHAT_ID);
        verify(trackSessionService, never()).start(anyLong());
        assertThat(captureSentMessage()).isNotBlank().doesNotContain("/start");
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
