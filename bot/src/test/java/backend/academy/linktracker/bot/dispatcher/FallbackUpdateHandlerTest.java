package backend.academy.linktracker.bot.dispatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pengrad.telegrambot.model.Update;
import org.junit.jupiter.api.Test;

class FallbackUpdateHandlerTest {

    private final FallbackUpdateHandler handler = new FallbackUpdateHandler();

    @Test
    void supports_whenUpdateIsNotNull_thenReturnsTrue() {
        assertThat(handler.supports(mock(Update.class))).isTrue();
    }

    @Test
    void supports_whenUpdateIsNull_thenReturnsFalse() {
        assertThat(handler.supports(null)).isFalse();
    }

    @Test
    void handle_acceptsAnyNonNullUpdate() {
        Update update = mock(Update.class);
        when(update.updateId()).thenReturn(123);

        handler.handle(update);

        verify(update).updateId();
    }
}
