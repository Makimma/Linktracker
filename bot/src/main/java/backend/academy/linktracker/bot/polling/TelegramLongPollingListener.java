package backend.academy.linktracker.bot.polling;

import backend.academy.linktracker.bot.dispatcher.TelegramUpdateDispatcher;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.TelegramException;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.GetUpdates;
import jakarta.annotation.PreDestroy;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramLongPollingListener {

    private final TelegramBot telegramBot;
    private final TelegramUpdateDispatcher updateDispatcher;
    private final TelegramProperties properties;

    @Autowired
    public TelegramLongPollingListener(
            TelegramBot telegramBot, TelegramUpdateDispatcher updateDispatcher, TelegramProperties properties) {
        this.telegramBot = telegramBot;
        this.updateDispatcher = updateDispatcher;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!properties.isPollingEnabled()) {
            log.atInfo().log("Telegram updates listener is disabled by configuration");
            return;
        }

        GetUpdates getUpdatesRequest = new GetUpdates()
                .limit(properties.getUpdatesLimit())
                .timeout((int) properties.getUpdatesTimeout().toSeconds());

        telegramBot.setUpdatesListener(this::processUpdates, this::handlePollingException, getUpdatesRequest);

        log.atInfo()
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

        for (Update update : updates) {
            processUpdate(update);
        }
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void handlePollingException(TelegramException ex) {
        log.atError().addKeyValue("errorMessage", ex.getMessage()).setCause(ex).log("Error during polling");
    }

    private void processUpdate(Update update) {
        int updateId = update.updateId();
        Long chatId = extractChatId(update);

        try {
            log.atDebug()
                    .addKeyValue("updateId", updateId)
                    .addKeyValue("chatId", chatId)
                    .log("Processing update");

            updateDispatcher.dispatch(update);

            log.atDebug()
                    .addKeyValue("updateId", updateId)
                    .addKeyValue("chatId", chatId)
                    .log("Update processed successfully");
        } catch (Exception ex) {
            log.atError()
                    .addKeyValue("updateId", updateId)
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Update processing failed; skipping update");
        }
    }

    private Long extractChatId(Update update) {
        if (update == null || update.message() == null || update.message().chat() == null) {
            return null;
        }
        return update.message().chat().id();
    }
}
