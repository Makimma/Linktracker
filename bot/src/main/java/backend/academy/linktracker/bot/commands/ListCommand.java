package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.updates.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class ListCommand implements Command {

    private final TelegramClient telegramClient;

    @Override
    public String name() {
        return "/list";
    }

    @Override
    public String description() {
        return "Вывести список всех отслеживаемых ссылок";
    }

    //TODO
    @Override
    public void handle(CommandContext commandContext) {
        telegramClient.sendMessage(commandContext.chatId(), "its ur list");
        //htpp/gRPC -> scrapper -> DB -> bot
    }
}
