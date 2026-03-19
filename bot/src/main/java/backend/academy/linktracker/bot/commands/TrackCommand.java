package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.clients.TelegramClient;
import backend.academy.linktracker.bot.clients.scrapper.ScrapperClient;
import backend.academy.linktracker.bot.exceptions.RequestException;
import backend.academy.linktracker.bot.exceptions.UnavailableException;
import backend.academy.linktracker.bot.services.TrackSessionService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class TrackCommand implements Command {

    private final TelegramClient telegramClient;
    private final TrackSessionService trackSessionService;
    private final ScrapperClient scrapperClient;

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
            log.atWarn()
                    .addKeyValue("chatId", commandContext.chatId())
                    .addKeyValue("command", name())
                    .setCause(ex)
                    .log("Failed to check chat existence in scrapper");

            telegramClient.sendMessage(commandContext.chatId(), "Ошибка, попробуйте позже");
            return;
        }

        trackSessionService.start(commandContext.chatId());
        telegramClient.sendMessage(commandContext.chatId(), "Отправьте ссылку для начала отслеживания");
    }
}
