package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperRestClient;
import backend.academy.linktracker.bot.exceptions.BadRequestException;
import backend.academy.linktracker.bot.exceptions.NotFoundException;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.requests.RemoveLinkRequest;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class UntrackCommand implements Command {

    private final TelegramClient telegramClient;
    private final ScrapperRestClient scrapperRestClient;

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
            telegramClient.sendMessage(commandContext.chatId(), "Отправьте ссылку в формате: /untrack <url>");
            return;
        }

        try {
            scrapperRestClient.deleteLink(commandContext.chatId(), new RemoveLinkRequest(link));
            telegramClient.sendMessage(commandContext.chatId(), "Ссылка удалена из отслеживания");
        } catch (BadRequestException ex) {
            telegramClient.sendMessage(commandContext.chatId(), "Некорректная ссылка. Отправьте корректный URL");
        } catch (NotFoundException | RequestException ex) {
            telegramClient.sendMessage(commandContext.chatId(), ex.getMessage());
        } catch (UnavailableException ex) {
            telegramClient.sendMessage(commandContext.chatId(), "Отслеживание временно недоступно");
        }
    }
}
