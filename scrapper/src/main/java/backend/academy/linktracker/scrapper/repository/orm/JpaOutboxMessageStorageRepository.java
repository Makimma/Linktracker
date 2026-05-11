package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.OutboxMessage;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaOutboxMessageStorageRepository extends JpaRepository<OutboxMessage, UUID> {}
