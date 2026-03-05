package backend.academy.linktracker.bot.polling;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.repository.UpdateOffsetRepository;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.TelegramException;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramLongPollingListener {

    private static final int MAX_UPDATE_PROCESSING_RETRIES = 3;

    private final TelegramBot telegramBot;
    private final TelegramUpdateDispatcher updateDispatcher;
    private final UpdateOffsetRepository offsetRepository;
    private final TelegramProperties properties;

    @Autowired
    public TelegramLongPollingListener(
            TelegramBot telegramBot,
            TelegramUpdateDispatcher updateDispatcher,
            UpdateOffsetRepository offsetRepository,
            TelegramProperties properties) {
        this.telegramBot = telegramBot;
        this.updateDispatcher = updateDispatcher;
        this.offsetRepository = offsetRepository;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        int offset = offsetRepository.getOffset();
        GetUpdates getUpdatesRequest = new GetUpdates()
                .offset(offset)
                .limit(properties.getUpdatesLimit())
                .timeout((int) properties.getUpdatesTimeout().toSeconds());

        telegramBot.setUpdatesListener(this::processUpdates, this::handlePollingException, getUpdatesRequest);

        log.atInfo()
                .addKeyValue("offset", offset)
                .addKeyValue("limit", properties.getUpdatesLimit())
                .addKeyValue("timeoutSeconds", properties.getUpdatesTimeout().toSeconds())
                .log("Telegram updates listener started");
    }

    @PreDestroy
    public void stop() {
        telegramBot.removeGetUpdatesListener();
        log.atInfo().log("Telegram updates listener stopped");
    }

    private int processUpdates(List<Update> updates) {
        if (updates == null || updates.isEmpty()) {
            return UpdatesListener.CONFIRMED_UPDATES_NONE;
        }

        int lastConfirmedUpdateId = UpdatesListener.CONFIRMED_UPDATES_NONE;
        for (Update update : updates) {
            processUpdate(update);
            lastConfirmedUpdateId = update.updateId();
        }
        return lastConfirmedUpdateId;
    }

    private void handlePollingException(TelegramException ex) {
        log.atError()
                .addKeyValue("offset", offsetRepository.getOffset())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("Error during polling");
    }

    private void processUpdate(Update update) {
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

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
