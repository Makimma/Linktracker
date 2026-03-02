package backend.academy.linktracker.bot.dispatcher;

import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.commands.CommandContext;
import backend.academy.linktracker.bot.commands.UnknownCommand;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.MessageEntity;
import com.pengrad.telegrambot.model.Update;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TelegramCommandDispatcher {

    private final Map<String, Command> commandMap;
    private final UnknownCommand unknownCommand;

    public TelegramCommandDispatcher(List<Command> commands, UnknownCommand unknownCommand) {
        this.commandMap = commands.stream()
                .filter(command -> command != unknownCommand)
                .collect(Collectors.toUnmodifiableMap(Command::name, Function.identity(), (a, b) -> {
                    throw new IllegalStateException("Duplicate command name: " + a.name());
                }));
        this.unknownCommand = unknownCommand;
    }

    public void dispatch(Update update) {
        Message message = update.message();
        if (message == null || message.text() == null) {
            return;
        }

        String text = message.text().trim();
        if (!text.startsWith("/")) {
            return;
        }

        ParsedCommand parsed = parseCommand(message, text);
        Command command = commandMap.getOrDefault(parsed.token(), unknownCommand);
        command.handle(new CommandContext(message.chat().id(), parsed.args()));
    }

    private ParsedCommand parseCommand(Message message, String text) {
        MessageEntity[] entities = message.entities();

        if (entities == null || entities.length == 0) {
            String rawToken = firstToken(text);
            String token = stripBotName(rawToken);

            // Args should be sliced by the original token length
            String args = text.length() > rawToken.length()
                    ? text.substring(rawToken.length()).trim()
                    : "";

            log.atDebug()
                    .addKeyValue("command", token)
                    .addKeyValue("hasArgs", !args.isBlank())
                    .addKeyValue("chatId", message.chat().id())
                    .log("Parsed command (no entities)");
            return new ParsedCommand(token, args);
        }

        Optional<MessageEntity> commandEntity = Arrays.stream(entities)
                .filter(e -> e.type() == MessageEntity.Type.bot_command && e.offset() == 0)
                .findFirst();

        if (commandEntity.isEmpty()) {
            // Message starts with '/', but telegram didnt mark a bot command at offset 0
            log.atDebug()
                    .addKeyValue("chatId", message.chat().id())
                    .addKeyValue("textStartsWithSlash", text.startsWith("/"))
                    .addKeyValue("entitiesCount", entities.length)
                    .log("Command entity not found; fallback to unknown");
            return new ParsedCommand(unknownCommand.name(), "");
        }

        MessageEntity entity = commandEntity.orElseThrow();
        int end = Math.min(text.length(), entity.offset() + entity.length());
        String token = stripBotName(text.substring(0, end));
        String args = text.length() > end ? text.substring(end).trim() : "";

        log.atDebug()
                .addKeyValue("command", token)
                .addKeyValue("hasArgs", !args.isBlank())
                .addKeyValue("chatId", message.chat().id())
                .log("Parsed command");
        return new ParsedCommand(token, args);
    }

    private String firstToken(String text) {
        return text.split("\\s+", 2)[0];
    }

    private String stripBotName(String token) {
        int at = token.indexOf('@');
        return at >= 0 ? token.substring(0, at) : token;
    }

    private record ParsedCommand(String token, String args) {}
}
