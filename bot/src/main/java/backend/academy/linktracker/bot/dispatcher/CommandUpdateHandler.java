package backend.academy.linktracker.bot.dispatcher;

import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(100)
@RequiredArgsConstructor
public class CommandUpdateHandler implements UpdateHandler {

    private final TelegramCommandDispatcher commandDispatcher;

    @Override
    public boolean supports(Update update) {
        if (update == null) {
            return false;
        }

        Message message = update.message();
        if (message == null || message.text() == null) {
            return false;
        }

        String text = message.text().trim();
        return text.startsWith("/");
    }

    @Override
    public void handle(Update update) {
        commandDispatcher.dispatch(update);
    }
}
