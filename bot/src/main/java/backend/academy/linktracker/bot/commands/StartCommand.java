package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.updates.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class StartCommand implements Command {

    private final TelegramClient telegramClient;

    @Override
    public String name() {
        return "/start";
    }

    @Override
    public String description() {
        return "Начало работы с ботом";
    }

    @Override
    public void handle(CommandContext commandContext) {
        telegramClient.sendMessage(
                commandContext.chatId(), "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды");
    }
}
