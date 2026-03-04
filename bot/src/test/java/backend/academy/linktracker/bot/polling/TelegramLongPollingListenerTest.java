package backend.academy.linktracker.bot.polling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.repository.UpdateOffsetRepository;
import com.pengrad.telegrambot.ExceptionHandler;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TelegramLongPollingListenerTest {

    @Test
    void startRegistersUpdatesListenerWithConfiguredRequest() {
        TelegramBot telegramBot = mock(TelegramBot.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramProperties properties = properties(Duration.ofMillis(1), 50, Duration.ofSeconds(15));
        TelegramLongPollingListener listener =
                new TelegramLongPollingListener(telegramBot, dispatcher, offsetRepository, properties);

        when(offsetRepository.getOffset()).thenReturn(42);

        listener.start();

        ArgumentCaptor<UpdatesListener> updatesListenerCaptor = ArgumentCaptor.forClass(UpdatesListener.class);
        ArgumentCaptor<ExceptionHandler> exceptionHandlerCaptor = ArgumentCaptor.forClass(ExceptionHandler.class);
        ArgumentCaptor<GetUpdates> getUpdatesCaptor = ArgumentCaptor.forClass(GetUpdates.class);
        verify(telegramBot)
                .setUpdatesListener(
                        updatesListenerCaptor.capture(), exceptionHandlerCaptor.capture(), getUpdatesCaptor.capture());

        GetUpdates getUpdates = getUpdatesCaptor.getValue();
        assertThat(getUpdates.getLimit()).isEqualTo(50);
        assertThat(getUpdates.getTimeoutSeconds()).isEqualTo(15);
        assertThat(getUpdates.getParameters()).containsEntry("offset", 42);
        assertThat(updatesListenerCaptor.getValue()).isNotNull();
        assertThat(exceptionHandlerCaptor.getValue()).isNotNull();
    }

    @Test
    void stopRemovesUpdatesListener() {
        TelegramBot telegramBot = mock(TelegramBot.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramBot, dispatcher, offsetRepository, properties(Duration.ZERO, 1, Duration.ZERO));

        listener.stop();

        verify(telegramBot).removeGetUpdatesListener();
    }

    @Test
    void updatesListenerDispatchesUpdatesAndSavesOffsets() {
        TelegramBot telegramBot = mock(TelegramBot.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramBot,
                dispatcher,
                offsetRepository,
                properties(Duration.ofMillis(1), 100, Duration.ofSeconds(20)));

        when(offsetRepository.getOffset()).thenReturn(0);

        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener(telegramBot);

        Update firstUpdate = mock(Update.class);
        when(firstUpdate.updateId()).thenReturn(100);
        Update secondUpdate = mock(Update.class);
        when(secondUpdate.updateId()).thenReturn(101);

        int confirmation = updatesListener.process(List.of(firstUpdate, secondUpdate));

        verify(dispatcher).dispatch(firstUpdate);
        verify(dispatcher).dispatch(secondUpdate);
        verify(offsetRepository).saveOffset(101);
        verify(offsetRepository).saveOffset(102);
        assertThat(confirmation).isEqualTo(101);
    }

    @Test
    void updatesListenerRetriesAndSkipsFailedUpdate() {
        TelegramBot telegramBot = mock(TelegramBot.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramBot,
                dispatcher,
                offsetRepository,
                properties(Duration.ofMillis(1), 100, Duration.ofSeconds(20)));

        when(offsetRepository.getOffset()).thenReturn(0);

        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener(telegramBot);

        Update update = mock(Update.class);
        when(update.updateId()).thenReturn(200);
        doThrow(new RuntimeException("boom")).when(dispatcher).dispatch(update);

        int confirmation = updatesListener.process(List.of(update));

        verify(dispatcher, times(3)).dispatch(update);
        verify(offsetRepository).saveOffset(201);
        assertThat(confirmation).isEqualTo(200);
    }

    @Test
    void updatesListenerReturnsNoneForEmptyBatch() {
        TelegramBot telegramBot = mock(TelegramBot.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramBot,
                dispatcher,
                offsetRepository,
                properties(Duration.ofMillis(1), 100, Duration.ofSeconds(20)));

        when(offsetRepository.getOffset()).thenReturn(0);

        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener(telegramBot);

        int confirmation = updatesListener.process(List.of());

        verify(dispatcher, never()).dispatch(any(Update.class));
        verify(offsetRepository, never()).saveOffset(anyInt());
        assertThat(confirmation).isEqualTo(UpdatesListener.CONFIRMED_UPDATES_NONE);
    }

    private static UpdatesListener captureUpdatesListener(TelegramBot telegramBot) {
        ArgumentCaptor<UpdatesListener> updatesListenerCaptor = ArgumentCaptor.forClass(UpdatesListener.class);
        verify(telegramBot)
                .setUpdatesListener(
                        updatesListenerCaptor.capture(), any(ExceptionHandler.class), any(GetUpdates.class));
        return updatesListenerCaptor.getValue();
    }

    private static TelegramProperties properties(Duration sleepDuration, int updatesLimit, Duration updatesTimeout) {
        TelegramProperties properties = new TelegramProperties();
        properties.setUpdateListenerSleep(sleepDuration);
        properties.setUpdatesLimit(updatesLimit);
        properties.setUpdatesTimeout(updatesTimeout);
        return properties;
    }
}
