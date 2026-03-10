package backend.academy.linktracker.scrapper.repository;

public interface TelegramChatRepository {

    void save(Long id);

    boolean existsById(Long id);

    void deleteById(Long id);
}
