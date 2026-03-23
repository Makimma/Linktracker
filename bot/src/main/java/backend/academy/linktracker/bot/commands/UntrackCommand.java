package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class UntrackCommand implements Command {

    private final TelegramClient telegramClient;
    private final ScrapperClient scrapperClient;

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public void handle(CommandContext commandContext) {
        String link = commandContext.args().trim();
        if (link.isBlank()) {
            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Укажите ссылку аргументом, например: /untrack https://example.com");
            return;
        }

        try {
            scrapperClient.deleteLink(commandContext.chatId(), new RemoveLinkRequest(link));
            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Ссылка удалена из отслеживания");
        } catch (BadRequestException ex) {
            log.atInfo()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("link", link)
                    .log("Received invalid link for untrack command");

            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Некорректная ссылка. Отправьте корректный URL");
        } catch (NotFoundException ex) {
            log.atInfo()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("link", link)
                    .log("Tracked link or chat was not found in scrapper");

            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Ссылка не найдена в отслеживаемых");
        } catch (RequestException ex) {
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("link", link)
                    .setCause(ex)
                    .log("Failed to remove tracked link in scrapper");

            telegramClient.sendMessage(commandContext.chatId(), ex.getMessage());
        } catch (UnavailableException ex) {
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .addKeyValue("link", link)
                    .setCause(ex)
                    .log("Scrapper is unavailable while removing tracked link");

            telegramClient.sendMessage(
                    commandContext.chatId(),
                    "Отслеживание временно недоступно");
        }
    }
}
