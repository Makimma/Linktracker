package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TelegramChatService {

    private final TelegramChatRepository telegramChatRepository;

    @Transactional
    public void createChat(Long id) {
        if (telegramChatRepository.existsById(id)) {
            throw new AlreadyExistsException("Chat already exists: chatId=" + id);
        }
        telegramChatRepository.save(new TelegramChat(id));
    }

    public boolean exists(Long id) {
        return telegramChatRepository.existsById(id);
    }

    public void ensureExists(Long id) {
        if (!telegramChatRepository.existsById(id)) {
            throw new NotFoundException("Chat doesn't exist: chatId=" + id);
        }
    }

    @Transactional
    public void deleteChat(Long id) {
        telegramChatRepository.deleteById(id);
    }
}
