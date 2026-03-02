package backend.academy.linktracker.bot.polling;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.repository.UpdateOffsetRepository;
import backend.academy.linktracker.bot.updates.TelegramClient;
import com.pengrad.telegrambot.model.Update;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramLongPollingListener {

    private static final int MAX_UPDATE_PROCESSING_RETRIES = 3;

    private final TelegramClient telegramClient;
    private final TelegramUpdateDispatcher updateDispatcher;
    private final UpdateOffsetRepository offsetRepository;
    private final TelegramProperties properties;
    private final ExecutorService executor;

    @Autowired
    public TelegramLongPollingListener(
            TelegramClient telegramClient,
            TelegramUpdateDispatcher updateDispatcher,
            UpdateOffsetRepository offsetRepository,
            TelegramProperties properties) {
        this(telegramClient, updateDispatcher, offsetRepository, properties, Executors.newSingleThreadExecutor());
    }

    TelegramLongPollingListener(
            TelegramClient telegramClient,
            TelegramUpdateDispatcher updateDispatcher,
            UpdateOffsetRepository offsetRepository,
            TelegramProperties properties,
            ExecutorService executor) {
        this.telegramClient = telegramClient;
        this.updateDispatcher = updateDispatcher;
        this.offsetRepository = offsetRepository;
        this.properties = properties;
        this.executor = executor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        executor.submit(this::poll);
        log.atInfo().log("Telegram long polling listener started");
    }

    @PreDestroy
    public void stop() {
        executor.shutdownNow();
        log.atInfo().log("Telegram long polling listener stopped");
    }

    private void poll() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    int offset = offsetRepository.getOffset();

                    log.atDebug().addKeyValue("offset", offset).log("Polling updates");

                    List<Update> updates = telegramClient.getUpdates(offset);
                    for (Update update : updates) {
                        processUpdate(update);
                    }
                } catch (InterruptedException ex) {
                    throw ex;
                } catch (Exception ex) {
                    log.atError()
                            .addKeyValue("offset", offsetRepository.getOffset())
                            .addKeyValue("errorMessage", ex.getMessage())
                            .setCause(ex)
                            .log("Error during polling");
                    sleep(properties.getUpdateListenerSleep());
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.atInfo().log("Polling interrupted; stopping");
        }
    }

    private void processUpdate(Update update) throws InterruptedException {
        int updateId = update.updateId();
        Long chatId = extractChatId(update);

        for (int attempt = 1; true; ++attempt) {
            try {
                log.atDebug()
                        .addKeyValue("updateId", updateId)
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("attempt", attempt)
                        .log("Processing update");

                updateDispatcher.dispatch(update);

                int newOffset = updateId + 1;
                offsetRepository.saveOffset(newOffset);

                log.atDebug()
                        .addKeyValue("newOffset", newOffset)
                        .addKeyValue("chatId", chatId)
                        .log("Offset updated");
                return;

            } catch (Exception ex) {
                if (attempt == MAX_UPDATE_PROCESSING_RETRIES) {
                    int newOffset = updateId + 1;
                    offsetRepository.saveOffset(newOffset);

                    log.atError()
                            .addKeyValue("updateId", updateId)
                            .addKeyValue("chatId", chatId)
                            .addKeyValue("attempt", attempt)
                            .addKeyValue("newOffset", newOffset)
                            .addKeyValue("errorMessage", ex.getMessage())
                            .setCause(ex)
                            .log("Update processing failed after retries; skipping update");
                    return;
                }

                log.atError()
                        .addKeyValue("updateId", updateId)
                        .addKeyValue("chatId", chatId)
                        .addKeyValue("attempt", attempt)
                        .addKeyValue("errorMessage", ex.getMessage())
                        .setCause(ex)
                        .log("Update processing error; retrying");

                sleep(properties.getUpdateListenerSleep());
            }
        }
    }

    private Long extractChatId(Update update) {
        if (update == null || update.message() == null || update.message().chat() == null) {
            return null;
        }
        return update.message().chat().id();
    }

    private void sleep(Duration duration) throws InterruptedException {
        Thread.sleep(duration.toMillis());
    }
}
