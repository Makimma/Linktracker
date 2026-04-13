package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class OrmTelegramChatRepository implements TelegramChatRepository {

    private final JpaTelegramChatStorageRepository jpaTelegramChatStorageRepository;

    @Override
    public TelegramChat save(TelegramChat chat) {
        return jpaTelegramChatStorageRepository.save(chat);
    }

    @Override
    public Optional<TelegramChat> findById(Long chatId) {
        return jpaTelegramChatStorageRepository.findById(chatId);
    }

    @Override
    public boolean existsById(Long chatId) {
        return jpaTelegramChatStorageRepository.existsById(chatId);
    }

    @Override
    public void deleteById(Long chatId) {
        jpaTelegramChatStorageRepository.deleteById(chatId);
    }
}
