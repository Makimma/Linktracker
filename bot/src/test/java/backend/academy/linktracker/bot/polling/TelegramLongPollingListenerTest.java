package backend.academy.linktracker.bot.polling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.ExceptionHandler;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(TelegramLongPollingListenerTest.TestConfig.class)
@TestPropertySource(
        properties = {
            "app.telegram.url=https://api.telegram.org/bot",
            "app.telegram.token=test-token",
            "app.telegram.update-listener-sleep=1ms",
            "app.telegram.updates-limit=50",
            "app.telegram.updates-timeout=15s"
        })
class TelegramLongPollingListenerTest {

    private TelegramBot telegramBot;
    private TelegramUpdateDispatcher dispatcher;
    private TelegramLongPollingListener listener;

    @Autowired
    private TelegramProperties properties;

    @BeforeEach
    void setUp() {
        telegramBot = mock(TelegramBot.class);
        dispatcher = mock(TelegramUpdateDispatcher.class);
        listener = newListener(properties);
    }

    @Test
    void start_whenCalled_thenRegistersUpdatesListenerWithConfiguredRequest() {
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
        assertThat(updatesListenerCaptor.getValue()).isNotNull();
        assertThat(exceptionHandlerCaptor.getValue()).isNotNull();
    }

    @Test
    void stop_whenCalled_thenRemovesUpdatesListener() {
        listener.stop();

        verify(telegramBot).removeGetUpdatesListener();
    }

    @Test
    void updatesListener_whenUpdatesProcessedSuccessfully_thenConfirmsLastUpdate() {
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
        assertThat(confirmation).isEqualTo(UpdatesListener.CONFIRMED_UPDATES_ALL);
    }

    @Test
    void updatesListener_whenDispatcherThrows_thenSkipsFailedUpdate() {
        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener();

        Update update = mock(Update.class);
        int currentUpdateId = 200;
        when(update.updateId()).thenReturn(currentUpdateId);
        doThrow(new RuntimeException("boom")).when(dispatcher).dispatch(update);

        int confirmation = updatesListener.process(List.of(update));

        verify(dispatcher).dispatch(update);
        assertThat(confirmation).isEqualTo(UpdatesListener.CONFIRMED_UPDATES_ALL);
    }

    @Test
    void updatesListener_whenBatchIsEmpty_thenReturnsNone() {
        listener.start();
        UpdatesListener updatesListener = captureUpdatesListener();

        int confirmation = updatesListener.process(List.of());

        verify(dispatcher, never()).dispatch(any(Update.class));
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
        return new TelegramLongPollingListener(telegramBot, dispatcher, properties);
    }

    @TestConfiguration
    @EnableConfigurationProperties(TelegramProperties.class)
    static class TestConfig {}
}
