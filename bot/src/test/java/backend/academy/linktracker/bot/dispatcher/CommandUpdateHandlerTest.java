package backend.academy.linktracker.bot.dispatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommandUpdateHandlerTest {

    private TelegramCommandDispatcher commandDispatcher;
    private CommandUpdateHandler handler;

    @BeforeEach
    void setUp() {
        commandDispatcher = mock(TelegramCommandDispatcher.class);
        handler = new CommandUpdateHandler(commandDispatcher);
    }

    @Test
    void supports_whenUpdateContainsSlashCommand_thenReturnsTrueOnlyForCommands() {
        assertThat(handler.supports(updateWithText("/start"))).isTrue();
        assertThat(handler.supports(updateWithText("   /help arg"))).isTrue();
        assertThat(handler.supports(updateWithText("hello"))).isFalse();
        assertThat(handler.supports(updateWithText("   "))).isFalse();
        assertThat(handler.supports(updateWithText(null))).isFalse();
        assertThat(handler.supports(noMessageUpdate())).isFalse();
        assertThat(handler.supports(null)).isFalse();
    }

    @Test
    void handle_whenCommandUpdateReceived_thenDelegatesToDispatcher() {
        Update update = updateWithText("/start");

        handler.handle(update);

        verify(commandDispatcher).dispatch(update);
    }

    @Test
    void handle_whenUpdateIsNotCommandAndSupportsGuardUsed_thenDoesNotDelegate() {
        Update update = updateWithText("plain text");

        if (handler.supports(update)) {
            handler.handle(update);
        }

        verify(commandDispatcher, never()).dispatch(update);
    }

    private static Update updateWithText(String text) {
        Update update = mock(Update.class);
        Message message = mock(Message.class);
        when(update.message()).thenReturn(message);
        when(message.text()).thenReturn(text);
        return update;
    }

    private static Update noMessageUpdate() {
        Update update = mock(Update.class);
        when(update.message()).thenReturn(null);
        return update;
    }
}



