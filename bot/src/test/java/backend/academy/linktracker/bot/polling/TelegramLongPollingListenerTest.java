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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TelegramLongPollingListenerTest {

    private TelegramBot telegramBot;
    private TelegramUpdateDispatcher dispatcher;
    private UpdateOffsetRepository offsetRepository;
    private TelegramLongPollingListener listener;

    @BeforeEach
    void setUp() {
        telegramBot = mock(TelegramBot.class);
        dispatcher = mock(TelegramUpdateDispatcher.class);
        offsetRepository = mock(UpdateOffsetRepository.class);
        when(offsetRepository.getOffset()).thenReturn(0);
        listener = newListener(properties(Duration.ofMillis(1), 100, Duration.ofSeconds(20)));
    }

    @Test
    void startRegistersUpdatesListenerWithConfiguredRequest() {
        TelegramLongPollingListener customListener =
                newListener(properties(Duration.ofMillis(1), 50, Duration.ofSeconds(15)));

        int initialOffset = 42;
        when(offsetRepository.getOffset()).thenReturn(initialOffset);

        customListener.start();

        ArgumentCaptor<UpdatesListener> updatesListenerCaptor = ArgumentCaptor.forClass(UpdatesListener.class);
        ArgumentCaptor<ExceptionHandler> exceptionHandlerCaptor = ArgumentCaptor.forClass(ExceptionHandler.class);
        ArgumentCaptor<GetUpdates> getUpdatesCaptor = ArgumentCaptor.forClass(GetUpdates.class);
        verify(telegramBot)
                .setUpdatesListener(
                        updatesListenerCaptor.capture(), exceptionHandlerCaptor.capture(), getUpdatesCaptor.capture());

        GetUpdates getUpdates = getUpdatesCaptor.getValue();
        assertThat(getUpdates.getLimit()).isEqualTo(50);
        assertThat(getUpdates.getTimeoutSeconds()).isEqualTo(15);
        assertThat(getUpdates.getParameters()).containsEntry("offset", initialOffset);
        assertThat(updatesListenerCaptor.getValue()).isNotNull();
        assertThat(exceptionHandlerCaptor.getValue()).isNotNull();
    }

    @Test
    void stopRemovesUpdatesListener() {
        listener.stop();

        verify(telegramBot).removeGetUpdatesListener();
    }

    @Test
    void updatesListenerDispatchesUpdatesAndSavesOffsets() {
        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener();

        Update firstUpdate = mock(Update.class);
        int firstUpdateId = 100;
        when(firstUpdate.updateId()).thenReturn(firstUpdateId);
        Update secondUpdate = mock(Update.class);
        int secondUpdateId = 101;
        when(secondUpdate.updateId()).thenReturn(secondUpdateId);

        int confirmation = updatesListener.process(List.of(firstUpdate, secondUpdate));

        verify(dispatcher).dispatch(firstUpdate);
        verify(dispatcher).dispatch(secondUpdate);
        verify(offsetRepository).saveOffset(firstUpdateId + 1);
        verify(offsetRepository).saveOffset(secondUpdateId + 1);
        assertThat(confirmation).isEqualTo(secondUpdateId);
    }

    @Test
    void updatesListenerRetriesAndSkipsFailedUpdate() {
        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener();

        Update update = mock(Update.class);
        int currentUpdateId = 200;
        when(update.updateId()).thenReturn(currentUpdateId);
        doThrow(new RuntimeException("boom")).when(dispatcher).dispatch(update);

        int confirmation = updatesListener.process(List.of(update));

        verify(dispatcher, times(3)).dispatch(update);
        verify(offsetRepository).saveOffset(currentUpdateId + 1);
        assertThat(confirmation).isEqualTo(currentUpdateId);
    }

    @Test
    void updatesListenerReturnsNoneForEmptyBatch() {
        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener();

        int confirmation = updatesListener.process(List.of());

        verify(dispatcher, never()).dispatch(any(Update.class));
        verify(offsetRepository, never()).saveOffset(anyInt());
        assertThat(confirmation).isEqualTo(UpdatesListener.CONFIRMED_UPDATES_NONE);
    }

    private UpdatesListener captureUpdatesListener() {
        ArgumentCaptor<UpdatesListener> updatesListenerCaptor = ArgumentCaptor.forClass(UpdatesListener.class);
        verify(telegramBot)
                .setUpdatesListener(
                        updatesListenerCaptor.capture(), any(ExceptionHandler.class), any(GetUpdates.class));
        return updatesListenerCaptor.getValue();
    }

    private TelegramLongPollingListener newListener(TelegramProperties properties) {
        return new TelegramLongPollingListener(telegramBot, dispatcher, offsetRepository, properties);
    }

    private static TelegramProperties properties(Duration sleepDuration, int updatesLimit, Duration updatesTimeout) {
        TelegramProperties properties = new TelegramProperties();
        properties.setUpdateListenerSleep(sleepDuration);
        properties.setUpdatesLimit(updatesLimit);
        properties.setUpdatesTimeout(updatesTimeout);
        return properties;
    }
}
