package backend.academy.linktracker.scrapper.services;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TelegramChatManagementService {

    private final TelegramChatService telegramChatService;
    private final SubscriptionService subscriptionService;

    public void createChat(Long chatId) {
        telegramChatService.createChat(chatId);
    }

    public void deleteChat(Long chatId) {
        telegramChatService.ensureExists(chatId);
        subscriptionService.removeSubscriptionsByChatId(chatId);
        telegramChatService.deleteChat(chatId);
    }

    public boolean chatExists(Long chatId) {
        return telegramChatService.exists(chatId);
    }
}
