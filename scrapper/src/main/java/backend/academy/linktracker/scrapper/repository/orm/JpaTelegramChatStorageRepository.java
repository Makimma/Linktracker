package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.TelegramChat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaTelegramChatStorageRepository extends JpaRepository<TelegramChat, Long> {}
