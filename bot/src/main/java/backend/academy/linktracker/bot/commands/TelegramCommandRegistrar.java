package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import com.pengrad.telegrambot.model.BotCommand;
import jakarta.annotation.PostConstruct;
import java.util.Comparator;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class TelegramCommandRegistrar {

    private final ObjectProvider<Command> objectProvider;
    private final TelegramClient telegramClient;

    @PostConstruct
    public void init() {
        List<BotCommand> botCommands = objectProvider.stream()
                .filter(command -> !(command instanceof UnknownCommand))
                .sorted(Comparator.comparing(Command::name))
                .map(command -> new BotCommand(command.name(), command.description()))
                .toList();

        try {
            telegramClient.setMyCommands(botCommands);
            log.atInfo()
                    .addKeyValue("commandsCount", botCommands.size())
                    .addKeyValue(
                            "commands",
                            botCommands.stream().map(BotCommand::command).toList())
                    .log("Telegram commands registered");
        } catch (Exception ex) {
            // Startup should continue on Telegram API failures.
            log.atWarn()
                    .addKeyValue("commandsCount", botCommands.size())
                    .addKeyValue(
                            "commands",
                            botCommands.stream().map(BotCommand::command).toList())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("Telegram commands registration skipped");
        }
    }
}
