package backend.academy.linktracker.bot.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class UntrackCommandTest {

    private static final Long CHAT_ID = 101L;
    private static final String LINK = "https://github.com/user/repo";

    private final TelegramClient telegramClient = Mockito.mock(TelegramClient.class);
    private final ScrapperClient scrapperClient = Mockito.mock(ScrapperClient.class);
    private final UntrackCommand command = new UntrackCommand(telegramClient, scrapperClient);

    @Test
    void handle_whenLinkProvided_thenDeletesTrackedLink() {
        command.handle(new CommandContext(CHAT_ID, LINK));

        verify(scrapperClient).deleteLink(eq(CHAT_ID), eq(new RemoveLinkRequest(LINK)));
        assertThat(captureSentMessage()).isEqualTo("Ссылка удалена из отслеживания");
    }

    @Test
    void handle_whenArgumentIsBlank_thenAsksForLinkFormat() {
        command.handle(new CommandContext(CHAT_ID, "   "));

        verify(scrapperClient, never()).deleteLink(any(), any());
        assertThat(captureSentMessage())
                .isEqualTo("Укажите ссылку аргументом, например: /untrack https://example.com");
    }

    @Test
    void handle_whenLinkIsInvalid_thenSendsValidationMessage() {
        doThrow(new BadRequestException("Invalid link request"))
                .when(scrapperClient)
                .deleteLink(eq(CHAT_ID), any(RemoveLinkRequest.class));

        command.handle(new CommandContext(CHAT_ID, LINK));

        assertThat(captureSentMessage()).isEqualTo("Некорректная ссылка. Отправьте корректный URL");
    }

    @Test
    void handle_whenRequestFails_thenSendsScrapperMessage() {
        doThrow(new NotFoundException("Chat or link doesn't exist"))
                .when(scrapperClient)
                .deleteLink(eq(CHAT_ID), any(RemoveLinkRequest.class));

        command.handle(new CommandContext(CHAT_ID, LINK));

        assertThat(captureSentMessage()).isEqualTo("Ссылка не найдена в отслеживаемых");
    }

    @Test
    void handle_whenScrapperUnavailable_thenSendsUnavailableMessage() {
        doThrow(new UnavailableException("Scrapper is unavailable"))
                .when(scrapperClient)
                .deleteLink(eq(CHAT_ID), any(RemoveLinkRequest.class));

        command.handle(new CommandContext(CHAT_ID, LINK));

        assertThat(captureSentMessage()).isEqualTo("Отслеживание временно недоступно");
    }

    private String captureSentMessage() {
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(CHAT_ID), messageCaptor.capture());
        return messageCaptor.getValue();
    }
}
