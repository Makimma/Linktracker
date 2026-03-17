package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class ListCommandTest {

    private static final Long CHAT_ID = 101L;

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final ScrapperRestClient scrapperRestClient = Mockito.mock(ScrapperRestClient.class);
    private final ListCommand command = new ListCommand(telegramClient, scrapperRestClient);

    @Test
    void handle_whenLinksExist_thenSendsFormattedList() {
        when(scrapperRestClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(
                                new LinkResponse(1L, "https://github.com/user/repo", List.of("work")),
                                new LinkResponse(2L, "https://stackoverflow.com/questions/123", List.of("docs"))),
                        2));

        command.handle(new CommandContext(CHAT_ID, ""));

        String message = captureSentMessage();
        assertThat(message).contains("https://github.com/user/repo");
        assertThat(message).contains("https://stackoverflow.com/questions/123");
    }

    @Test
    void handle_whenTagProvided_thenFiltersLinksByTag() {
        when(scrapperRestClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(
                                new LinkResponse(1L, "https://github.com/user/repo", List.of("work")),
                                new LinkResponse(2L, "https://stackoverflow.com/questions/123", List.of("docs"))),
                        2));

        command.handle(new CommandContext(CHAT_ID, "work"));

        String message = captureSentMessage();
        assertThat(message).contains("https://github.com/user/repo");
        assertThat(message).doesNotContain("https://stackoverflow.com/questions/123");
        assertThat(message).contains("work");
    }

    @Test
    void handle_whenNoLinksExist_thenSendsEmptyListMessage() {
        when(scrapperRestClient.getLinks(CHAT_ID)).thenReturn(new ListLinksResponse(List.of(), 0));

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenNoLinksMatchTag_thenSendsEmptyListMessage() {
        when(scrapperRestClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(new LinkResponse(1L, "https://github.com/user/repo", List.of("work"))), 1));

        command.handle(new CommandContext(CHAT_ID, "docs"));

        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenScrapperReturnsRequestError_thenSendsErrorMessage() {
        doThrow(new NotFoundException("Chat doesn't exist")).when(scrapperRestClient).getLinks(CHAT_ID);

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isEqualTo("Chat doesn't exist");
    }

    @Test
    void handle_whenScrapperIsUnavailable_thenSendsUnavailableMessage() {
        doThrow(new UnavailableException("Scrapper is unavailable"))
                .when(scrapperRestClient)
                .getLinks(CHAT_ID);

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isNotBlank();
    }

    private String captureSentMessage() {
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(CHAT_ID), messageCaptor.capture());
        return messageCaptor.getValue();
    }
}
