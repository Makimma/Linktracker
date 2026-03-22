package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Link;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaLinkStorageRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByUrl(String url);

    boolean existsByUrl(String url);
}
