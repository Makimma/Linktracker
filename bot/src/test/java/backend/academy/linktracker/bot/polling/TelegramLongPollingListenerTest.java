package backend.academy.linktracker.bot.polling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.repository.UpdateOffsetRepository;
import backend.academy.linktracker.bot.updates.TelegramClient;
import com.pengrad.telegrambot.model.Update;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class TelegramLongPollingListenerTest {

    @Test
    void processUpdateDispatchesAndSavesNextOffset() {
        TelegramClient telegramClient = mock(TelegramClient.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramClient, dispatcher, offsetRepository, properties(Duration.ofMillis(1)));

        Update update = mock(Update.class);
        Mockito.when(update.updateId()).thenReturn(100);

        ReflectionTestUtils.invokeMethod(listener, "processUpdate", update);

        verify(dispatcher).dispatch(update);
        verify(offsetRepository).saveOffset(101);
    }

    @Test
    void processUpdateSavesOffsetWhenDispatcherFailsAfterRetries() {
        TelegramClient telegramClient = mock(TelegramClient.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramClient, dispatcher, offsetRepository, properties(Duration.ofMillis(1)));

        Update update = mock(Update.class);
        Mockito.when(update.updateId()).thenReturn(200);
        doThrow(new RuntimeException("boom")).when(dispatcher).dispatch(update);

        ReflectionTestUtils.invokeMethod(listener, "processUpdate", update);

        verify(dispatcher, times(3)).dispatch(update);
        verify(offsetRepository).saveOffset(201);
    }

    @Test
    void pollRetriesAfterException() throws InterruptedException {
        TelegramClient telegramClient = mock(TelegramClient.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramClient, dispatcher, offsetRepository, properties(Duration.ofMillis(1)));

        Mockito.when(offsetRepository.getOffset()).thenReturn(15);

        AtomicInteger calls = new AtomicInteger(0);
        CountDownLatch retryObserved = new CountDownLatch(1);

        Mockito.when(telegramClient.getUpdates(anyInt())).thenAnswer(invocation -> {
            if (calls.incrementAndGet() == 1) {
                throw new RuntimeException("temporary error");
            }
            retryObserved.countDown();
            return List.of();
        });

        try {
            listener.start();
            assertThat(retryObserved.await(1, TimeUnit.SECONDS)).isTrue();
        } finally {
            listener.stop();
        }

        assertThat(calls.get()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void startAndStopControlPollingExecutorLifecycle() throws InterruptedException {
        TelegramClient telegramClient = mock(TelegramClient.class);
        TelegramUpdateDispatcher dispatcher = mock(TelegramUpdateDispatcher.class);
        UpdateOffsetRepository offsetRepository = mock(UpdateOffsetRepository.class);
        TelegramLongPollingListener listener = new TelegramLongPollingListener(
                telegramClient, dispatcher, offsetRepository, properties(Duration.ofMillis(1)));

        Mockito.when(offsetRepository.getOffset()).thenReturn(0);
        CountDownLatch latch = new CountDownLatch(1);
        Mockito.when(telegramClient.getUpdates(0)).thenAnswer(invocation -> {
            latch.countDown();
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("interrupted", e);
            }
            return List.of();
        });

        listener.start();
        assertThat(latch.await(1, TimeUnit.SECONDS)).isTrue();
        listener.stop();

        ExecutorService executor = (ExecutorService) ReflectionTestUtils.getField(listener, "executor");
        assertThat(executor).isNotNull();
        assertThat(executor.isShutdown()).isTrue();
    }

    private static TelegramProperties properties(Duration sleepDuration) {
        TelegramProperties properties = new TelegramProperties();
        properties.setUpdateListenerSleep(sleepDuration);
        return properties;
    }
}
