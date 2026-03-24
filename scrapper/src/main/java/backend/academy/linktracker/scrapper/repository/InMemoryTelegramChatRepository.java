package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class InMemoryTelegramChatRepository implements TelegramChatRepository {

    private final Set<TelegramChat> chats = new HashSet<>();

    @Override
    public void save(Long id) {
        chats.add(new TelegramChat(id));
    }

    @Override
    public boolean existsById(Long id) {
        return chats.contains(new TelegramChat(id));
    }

    @Override
    public void deleteById(Long id) {
        chats.remove(new TelegramChat(id));
    }
}
