package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TelegramChatService {

    private final TelegramChatRepository telegramChatRepository;

    public void createChat(Long id) {
        if (telegramChatRepository.existsById(id)) {
            throw new AlreadyExistsException("Chat already exists");
        }
        telegramChatRepository.save(new TelegramChat(id));
    }

    public boolean exists(Long id) {
        return telegramChatRepository.existsById(id);
    }

    public void ensureExists(Long id) {
        if (!telegramChatRepository.existsById(id)) {
            throw new NotFoundException("Chat doesn't exist");
        }
    }

    public void deleteChat(Long id) {
        ensureExists(id);
        telegramChatRepository.deleteById(id);
    }
}
