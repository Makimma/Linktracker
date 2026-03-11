package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperGrpcClient;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.services.TrackSessionService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class TrackCommand implements Command {

    private final TelegramClient telegramClient;
    private final TrackSessionService trackSessionService;
    //    private final ScrapperClient scrapperClient;
    private final ScrapperGrpcClient scrapperClient;

    @Override
    public String name() {
        return "/track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    @Override
    public void handle(CommandContext commandContext) {
        try {
            if (!scrapperClient.chatExists(commandContext.chatId())) {
                telegramClient.sendMessage(commandContext.chatId(), "Используйте /start перед отслеживанием ссылки");
                return;
            }
        } catch (RequestException | UnavailableException ex) {
            telegramClient.sendMessage(commandContext.chatId(), "Ошибка, попробуйте позже");
            return;
        }

        trackSessionService.start(commandContext.chatId());
        telegramClient.sendMessage(commandContext.chatId(), "Отправьте ссылку для начала отслеживания");
    }
}
