package backend.academy.linktracker.bot.dispatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.AddLinkRequest;
import backend.academy.linktracker.bot.responses.LinkResponse;
import backend.academy.linktracker.bot.responses.ListLinksResponse;
import backend.academy.linktracker.bot.services.TrackSessionService;
import backend.academy.linktracker.bot.state.TrackSession;
import backend.academy.linktracker.bot.state.TrackStep;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TrackConversationUpdateHandlerTest {

    private static final Long CHAT_ID = 101L;

    private TelegramClient telegramClient;
    private ScrapperRestClient scrapperRestClient;
    private TrackSessionService trackSessionService;
    private TelegramCommandDispatcher commandDispatcher;
    private TrackConversationUpdateHandler handler;

    @BeforeEach
    void setUp() {
        telegramClient = mock(TelegramClient.class);
        scrapperRestClient = mock(ScrapperRestClient.class);
        trackSessionService = mock(TrackSessionService.class);
        commandDispatcher = mock(TelegramCommandDispatcher.class);
        handler = new TrackConversationUpdateHandler(
                telegramClient, scrapperRestClient, trackSessionService, commandDispatcher);
    }

    @Test
    void supports_whenSessionExistsForChat_thenReturnsTrue() {
        when(trackSessionService.exists(CHAT_ID)).thenReturn(true);

        boolean result = handler.supports(textUpdate("hello", CHAT_ID));

        assertThat(result).isTrue();
    }

    @Test
    void handle_whenCancelCommandReceived_thenCancelsSession() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null)));

        Update update = textUpdate("/cancel", CHAT_ID);

        handler.handle(update);

        verify(trackSessionService).cancel(CHAT_ID);
        verify(commandDispatcher, never()).dispatch(any());
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenAnotherCommandReceived_thenCancelsSessionAndDelegates() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null)));

        Update update = textUpdate("/help", CHAT_ID);

        handler.handle(update);

        verify(trackSessionService).cancel(CHAT_ID);
        verify(commandDispatcher).dispatch(update);
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenLinkIsInvalid_thenKeepsWaitingForLink() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null)));

        handler.handle(textUpdate("tbank://github.com/user/repo", CHAT_ID));

        verify(trackSessionService, never()).saveLink(any(), any());
        assertThat(captureSentMessage()).isNotBlank().contains("http").contains("https");
    }

    @Test
    void handle_whenLinkAlreadyTracked_thenSendsDuplicateMessage() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null)));
        when(scrapperRestClient.getLinks(CHAT_ID))
                .thenReturn(new ListLinksResponse(
                        List.of(new LinkResponse(1L, "https://github.com/user/repo", List.of("work"))), 1));

        handler.handle(textUpdate("https://github.com/user/repo", CHAT_ID));

        verify(trackSessionService, never()).saveLink(any(), any());
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenValidNewLink_thenSavesLinkAndRequestsTags() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_LINK, null)));
        when(scrapperRestClient.getLinks(CHAT_ID)).thenReturn(new ListLinksResponse(List.of(), 0));

        handler.handle(textUpdate("https://github.com/user/repo", CHAT_ID));

        verify(trackSessionService).saveLink(CHAT_ID, "https://github.com/user/repo");
        assertThat(captureSentMessage()).isNotBlank().contains("-");
    }

    @Test
    void handle_whenTagsProvided_thenCreatesSubscriptionAndFinishesSession() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(
                        Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_TAGS, "https://github.com/user/repo")));

        handler.handle(textUpdate("work, docs, work", CHAT_ID));

        verify(scrapperRestClient)
                .createLink(
                        eq(CHAT_ID),
                        argThat((AddLinkRequest request) -> request.link().equals("https://github.com/user/repo")
                                && request.tags().equals(List.of("work", "docs"))));
        verify(trackSessionService).finish(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenCreateLinkReturnsAlreadyExists_thenFinishesSessionAndSendsDuplicateMessage() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(
                        Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_TAGS, "https://github.com/user/repo")));
        doThrow(new AlreadyExistsException("Link already tracked"))
                .when(scrapperRestClient)
                .createLink(any(), any(AddLinkRequest.class));

        handler.handle(textUpdate("-", CHAT_ID));

        verify(trackSessionService).finish(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank();
    }

    @Test
    void handle_whenCreateLinkFailsBecauseServiceUnavailable_thenKeepsSessionActive() {
        when(trackSessionService.findByChatId(CHAT_ID))
                .thenReturn(
                        Optional.of(new TrackSession(CHAT_ID, TrackStep.WAITING_TAGS, "https://github.com/user/repo")));
        doThrow(new UnavailableException("Scrapper is unavailable"))
                .when(scrapperRestClient)
                .createLink(any(), any(AddLinkRequest.class));

        handler.handle(textUpdate("work", CHAT_ID));

        verify(trackSessionService, never()).finish(CHAT_ID);
        assertThat(captureSentMessage()).isNotBlank().contains("/cancel");
    }

    private String captureSentMessage() {
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(telegramClient).sendMessage(eq(CHAT_ID), messageCaptor.capture());
        return messageCaptor.getValue();
    }

    private static Update textUpdate(String text, Long chatId) {
        Update update = mock(Update.class);
        Message message = mock(Message.class);
        Chat chat = mock(Chat.class);

        when(update.message()).thenReturn(message);
        when(message.text()).thenReturn(text);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(chatId);

        return update;
    }
}
