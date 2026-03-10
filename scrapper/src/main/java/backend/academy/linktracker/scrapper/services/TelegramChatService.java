package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.exceptions.AlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.TelegramChatRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TelegramChatService {

    private final TelegramChatRepository telegramChatRepository;
    private final SubscriptionService subscriptionService;

    public void save(Long id) {
        if (telegramChatRepository.existsById(id)) {
            throw new AlreadyExistsException("Chat already exist");
        }
        telegramChatRepository.save(id);
    }

    public boolean exists(Long id) {
        return telegramChatRepository.existsById(id);
    }

    public void delete(Long id) {
        if (!telegramChatRepository.existsById(id)) {
            throw new NotFoundException("Chat doesn't exists");
        }
        subscriptionService.removeAllByChatId(id);
        telegramChatRepository.deleteById(id);
    }
}
