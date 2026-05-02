package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.cache.LinkListCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TelegramChatManagementService {

    private final TelegramChatService telegramChatService;
    private final SubscriptionService subscriptionService;
    private final LinkListCache linkListCache;

    @Transactional
    public void createChat(Long chatId) {
        telegramChatService.createChat(chatId);
    }

    @Transactional
    public void deleteChat(Long chatId) {
        telegramChatService.ensureExists(chatId);
        subscriptionService.removeSubscriptionsByChatId(chatId);
        telegramChatService.deleteChat(chatId);
        linkListCache.evict(chatId);
    }

    public boolean chatExists(Long chatId) {
        return telegramChatService.exists(chatId);
    }
}
