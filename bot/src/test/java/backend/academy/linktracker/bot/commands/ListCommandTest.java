package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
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
    private final ScrapperClient scrapperClient = Mockito.mock(ScrapperClient.class);
    private final ListCommand command = new ListCommand(telegramClient, scrapperClient);

    @Test
    void handle_whenLinksExist_thenSendsFormattedList() {
        when(scrapperClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(
                                new LinkResponse(1L, "https://github.com/user/repo", List.of("work")),
                                new LinkResponse(2L, "https://stackoverflow.com/questions/123", List.of("docs"))),
                        2));

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage())
                .isEqualTo("""
                        Отслеживаемые ссылки:
                        1. https://github.com/user/repo [work]
                        2. https://stackoverflow.com/questions/123 [docs]""");
    }

    @Test
    void handle_whenTagProvided_thenFiltersLinksByTag() {
        when(scrapperClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(
                                new LinkResponse(1L, "https://github.com/user/repo", List.of("work")),
                                new LinkResponse(2L, "https://stackoverflow.com/questions/123", List.of("docs"))),
                        2));

        command.handle(new CommandContext(CHAT_ID, "work"));

        assertThat(captureSentMessage()).isEqualTo("Отслеживаемые ссылки с тегом 'work':\n1. https://github.com/user/repo [work]");
    }

    @Test
    void handle_whenNoLinksExist_thenSendsEmptyListMessage() {
        when(scrapperClient.getLinks(CHAT_ID)).thenReturn(new ListLinksResponse(List.of(), 0));

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isEqualTo("Нет отслеживаемых ссылок");
    }

    @Test
    void handle_whenNoLinksMatchTag_thenSendsEmptyListMessage() {
        when(scrapperClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(new LinkResponse(1L, "https://github.com/user/repo", List.of("work"))), 1));

        command.handle(new CommandContext(CHAT_ID, "docs"));

        assertThat(captureSentMessage()).isEqualTo("Нет отслеживаемых ссылок");
    }

    @Test
    void handle_whenScrapperReturnsRequestError_thenSendsErrorMessage() {
        doThrow(new NotFoundException("Chat doesn't exist")).when(scrapperClient).getLinks(CHAT_ID);

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isEqualTo("Chat doesn't exist");
    }

    @Test
    void handle_whenScrapperIsUnavailable_thenSendsUnavailableMessage() {
        doThrow(new UnavailableException("Scrapper is unavailable"))
                .when(scrapperClient)
                .getLinks(CHAT_ID);

        command.handle(new CommandContext(CHAT_ID, ""));

        assertThat(captureSentMessage()).isEqualTo("Ошибка бота, попробуйте позже ((");
    }

    private String captureSentMessage() {
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(CHAT_ID), messageCaptor.capture());
        return messageCaptor.getValue();
    }
}
