package backend.academy.linktracker.scrapper.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.cache.LinkListCache;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TelegramChatManagementServiceTest {

    private static final Long CHAT_ID = 1L;

    private final TelegramChatService telegramChatService = Mockito.mock(TelegramChatService.class);
    private final SubscriptionService subscriptionService = Mockito.mock(SubscriptionService.class);
    private final LinkListCache linkListCache = Mockito.mock(LinkListCache.class);
    private final TelegramChatManagementService service =
            new TelegramChatManagementService(telegramChatService, subscriptionService, linkListCache);

    @Test
    void createChat_delegatesToTelegramChatService() {
        service.createChat(CHAT_ID);

        verify(telegramChatService).createChat(CHAT_ID);
    }

    @Test
    void deleteChat_whenChatExists_thenRemovesSubscriptionsAndDeletesChat() {
        service.deleteChat(CHAT_ID);

        verify(telegramChatService).ensureExists(CHAT_ID);
        verify(subscriptionService).removeSubscriptionsByChatId(CHAT_ID);
        verify(telegramChatService).deleteChat(CHAT_ID);
        verify(linkListCache).evict(CHAT_ID);
    }

    @Test
    void deleteChat_whenChatDoesNotExist_thenDoesNotRemoveSubscriptionsOrDeleteChat() {
        doThrow(new NotFoundException("Chat doesn't exist: chatId=" + CHAT_ID))
                .when(telegramChatService)
                .ensureExists(CHAT_ID);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.deleteChat(CHAT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Chat doesn't exist: chatId=" + CHAT_ID);

        verify(subscriptionService, never()).removeSubscriptionsByChatId(CHAT_ID);
        verify(telegramChatService, never()).deleteChat(CHAT_ID);
        verify(linkListCache, never()).evict(CHAT_ID);
    }

    @Test
    void chatExists_returnsRepositoryState() {
        Mockito.when(telegramChatService.exists(CHAT_ID)).thenReturn(true);

        assertThat(service.chatExists(CHAT_ID)).isTrue();
        verify(telegramChatService).exists(CHAT_ID);
    }
}
