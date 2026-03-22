package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import java.util.Optional;

public interface TelegramChatRepository {

    TelegramChat save(TelegramChat chat);

    Optional<TelegramChat> findById(Long chatId);

    boolean existsById(Long chatId);

    void deleteById(Long chatId);
}
