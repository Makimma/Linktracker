package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.updates.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class UntrackCommand implements Command {

    private final TelegramClient telegramClient;

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    //TODO
    @Override
    public void handle(CommandContext commandContext) {
        telegramClient.sendMessage(commandContext.chatId(), "its untrack");
        //htpp/gRPC -> scrapper -> DB -> bot
    }
}
