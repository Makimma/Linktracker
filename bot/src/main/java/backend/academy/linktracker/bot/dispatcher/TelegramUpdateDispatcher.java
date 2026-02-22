package backend.academy.linktracker.bot.dispatcher;

import com.pengrad.telegrambot.model.Update;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class TelegramUpdateDispatcher {

    private final TelegramCommandDispatcher telegramCommandDispatcher;

    public void dispatch(Update update) {
        if (update.message() != null
                && update.message().text() != null
                && !update.message().text().isBlank()) {
            telegramCommandDispatcher.dispatch(update);
        }
    }
}
