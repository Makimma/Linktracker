package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.updates.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class TrackCommand implements Command {

    private final TelegramClient telegramClient;

    @Override
    public String name() {
        return "/track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    //TODO
    @Override
    public void handle(CommandContext commandContext) {
        telegramClient.sendMessage(commandContext.chatId(), "its track message");
        //htpp/gRPC -> scrapper -> DB -> bot
    }
}
