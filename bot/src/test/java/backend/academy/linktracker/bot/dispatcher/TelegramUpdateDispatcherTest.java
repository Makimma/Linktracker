package backend.academy.linktracker.bot.dispatcher;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TelegramUpdateDispatcherTest {

    private UpdateHandler first;
    private UpdateHandler second;
    private TelegramUpdateDispatcher updateDispatcher;
    private Update update;

    @BeforeEach
    void setUp() {
        first = mock(UpdateHandler.class);
        second = mock(UpdateHandler.class);
        updateDispatcher = new TelegramUpdateDispatcher(List.of(first, second));
        update = mock(Update.class);
    }

    @Test
    void dispatch_whenFirstHandlerSupportsUpdate_thenUsesFirstMatchingHandler() {
        when(first.supports(update)).thenReturn(true);
        when(second.supports(update)).thenReturn(true);

        updateDispatcher.dispatch(update);

        verify(first).supports(update);
        verify(first).handle(update);
        verify(second, never()).handle(update);
    }

    @Test
    void dispatch_whenCurrentHandlerDoesNotSupportUpdate_thenTriesNextHandler() {
        when(first.supports(update)).thenReturn(false);
        when(second.supports(update)).thenReturn(true);

        updateDispatcher.dispatch(update);

        verify(first).supports(update);
        verify(second).supports(update);
        verify(second).handle(update);
        verify(first, never()).handle(update);
    }

    @Test
    void dispatch_whenNoHandlersSupportUpdate_thenDoesNothing() {
        when(first.supports(update)).thenReturn(false);
        when(second.supports(update)).thenReturn(false);

        updateDispatcher.dispatch(update);

        verify(first, never()).handle(update);
        verify(second, never()).handle(update);
    }
}



