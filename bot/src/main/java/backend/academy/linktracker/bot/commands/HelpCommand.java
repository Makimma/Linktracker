package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.updates.TelegramClient;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class HelpCommand implements Command {

    private final TelegramClient telegramClient;
    private final ObjectProvider<Command> commandProvider;

    @Override
    public String name() {
        return "/help";
    }

    @Override
    public String description() {
        return "Список доступных команд";
    }

    @Override
    public void handle(CommandContext commandContext) {
        // Include this command explicitly because provider.stream() may omit it in the current context.
        String message = Stream.concat(Stream.of(this), commandProvider.stream().filter(c -> c != this))
                .filter(cmd -> !(cmd instanceof UnknownCommand))
                .sorted(Comparator.comparing(Command::name))
                .map(cmd -> cmd.name() + " — " + cmd.description())
                .collect(Collectors.joining("\n"));

        telegramClient.sendMessage(commandContext.chatId(), message);
    }
}
