package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.clients.TelegramClient;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@AllArgsConstructor
public class BotUpdatesService {

    private final TelegramClient telegramClient;

    public void sendMessages(Long id, String url, String description, List<Long> tgChatIds) {
        for (Long chatId : tgChatIds) {
            telegramClient.sendMessage(chatId, "Обновление: " + url + " " + description);
        }
    }

}
