package backend.academy.linktracker.bot.dispatcher;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TelegramUpdateDispatcherTest {

    @Test
    void forwardsOnlyNonBlankTextMessages() {
        TelegramCommandDispatcher commandDispatcher = mock(TelegramCommandDispatcher.class);
        TelegramUpdateDispatcher updateDispatcher = new TelegramUpdateDispatcher(commandDispatcher);

        Update update = updateWithText("/start");
        updateDispatcher.dispatch(update);

        verify(commandDispatcher).dispatch(update);
    }

    @Test
    void ignoresNullOrBlankMessages() {
        TelegramCommandDispatcher commandDispatcher = mock(TelegramCommandDispatcher.class);
        TelegramUpdateDispatcher updateDispatcher = new TelegramUpdateDispatcher(commandDispatcher);

        Update noMessage = mock(Update.class);
        Update blankText = updateWithText("  ");
        Update nullText = updateWithText(null);

        updateDispatcher.dispatch(noMessage);
        updateDispatcher.dispatch(blankText);
        updateDispatcher.dispatch(nullText);

        verify(commandDispatcher, never()).dispatch(noMessage);
        verify(commandDispatcher, never()).dispatch(blankText);
        verify(commandDispatcher, never()).dispatch(nullText);
    }

    private static Update updateWithText(String text) {
        Update update = mock(Update.class);
        Message message = mock(Message.class);

        Mockito.when(update.message()).thenReturn(message);
        Mockito.when(message.text()).thenReturn(text);

        return update;
    }
}
