package backend.academy.linktracker.bot.polling;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.repository.UpdateOffsetRepository;
import backend.academy.linktracker.bot.updates.TelegramClient;
import com.pengrad.telegrambot.model.Update;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@Slf4j
@AllArgsConstructor
public class TelegramLongPollingListener {

    private final TelegramClient telegramClient;
    private final TelegramUpdateDispatcher updateDispatcher;
    private final UpdateOffsetRepository offsetRepository;
    private final TelegramProperties properties;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @PostConstruct
    public void start() {
        executor.submit(this::poll);
        log.atInfo()
            .log("Telegram long polling listener started");
    }

    @PreDestroy
    public void stop() {
        executor.shutdownNow();
        log.atInfo()
            .log("Telegram long polling listener stopped");
    }

    private void poll() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                int offset = offsetRepository.getOffset();

                log.atDebug()
                    .addKeyValue("offset", offset)
                    .log("Polling updates");

                List<Update> updates = telegramClient.getUpdates(offset);

                for (Update update : updates) {
                    processUpdate(update);
                }

            } catch (Exception ex) {
                if (Thread.currentThread().isInterrupted()) {
                    Thread.currentThread().interrupt();
                    log.atInfo()
                        .log("Polling interrupted; stopping");
                    break;
                }
                log.atError()
                    .addKeyValue("offset", offsetRepository.getOffset())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Error during polling");
                sleep(properties.getUpdateListenerSleep());
            }
        }
    }

    private void processUpdate(Update update) {
        try {
            log.atDebug()
                .addKeyValue("updateId", update.updateId())
                .log("Processing update");

            updateDispatcher.dispatch(update);

            int newOffset = update.updateId() + 1;
            offsetRepository.saveOffset(newOffset);

            log.atDebug()
                .addKeyValue("newOffset", newOffset)
                .log("Offset updated");

        } catch (Exception ex) {
            log.atError()
                .addKeyValue("updateId", update.updateId())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Update processing error");
        }
    }

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
