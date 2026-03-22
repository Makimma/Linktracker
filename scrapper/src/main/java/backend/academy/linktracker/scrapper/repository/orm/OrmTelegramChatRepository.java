package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrmTelegramChatRepository implements TelegramChatRepository {

    private final JpaTelegramChatStorageRepository jpaTelegramChatStorageRepository;

    @Override
    @Transactional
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
    @Transactional
    public void deleteById(Long chatId) {
        jpaTelegramChatStorageRepository.deleteById(chatId);
    }
}
