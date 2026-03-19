package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.AlreadyExistsException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class StartCommand implements Command {

    private final TelegramClient telegramClient;
    private final ScrapperClient scrapperClient;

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
        try {
            scrapperClient.createChat(commandContext.chatId());
            telegramClient.sendMessage(
                    commandContext.chatId(), "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды");
        } catch (AlreadyExistsException ex) {
            log.atInfo()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .log("Chat already registered in scrapper");

            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Вы уже зарегистрированы. Используйте /help, чтобы посмотреть доступные команды.");
        } catch (RequestException | UnavailableException ex) {
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .setCause(ex)
                    .log("Failed to register chat in scrapper");

            telegramClient.sendMessage(commandContext.chatId(), "Не получилось зарегистрировать чат, попробуйте позже");
        }
    }
}
