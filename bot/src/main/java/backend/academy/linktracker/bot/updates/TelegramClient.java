package backend.academy.linktracker.bot.updates;

import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.BaseRequest;
import com.pengrad.telegrambot.request.GetUpdates;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import com.pengrad.telegrambot.response.BaseResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class TelegramClient {

    private final TelegramBot telegramBot;
    private final TelegramProperties properties;

    public List<Update> getUpdates(int offset) {
        return executeOrThrow(new GetUpdates()
                        .limit(properties.getUpdatesLimit())
                        .offset(offset)
                        .timeout((int) properties.getUpdatesTimeout().toSeconds()))
                .updates();
    }

    public Message sendMessage(Long chatId, String text) {
        return executeOrThrow(new SendMessage(chatId.toString(), text)).message();
    }

    public Boolean setMyCommands(List<BotCommand> botCommands) {
        return executeOrThrow(new SetMyCommands(botCommands.toArray(new BotCommand[0])))
                .isOk();
    }

    private <R extends BaseResponse> R executeOrThrow(BaseRequest<?, R> baseRequest) {
        var response = telegramBot.execute(baseRequest);

        if (!response.isOk()) {
            throw new IllegalStateException("Telegram API error: " + response.description());
        }
        return response;
    }
}
