package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class UnknownCommand implements Command {

    private final TelegramClient telegramClient;

    @Override
    public String name() {
        return "__unknown__";
    }

    @Override
    public String description() {
        return "Fallback for unknown commands";
    }

    @Override
    public void handle(CommandContext commandContext) {
        telegramClient.sendMessage(
                commandContext.chatId(),
                "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд");
    }
}
