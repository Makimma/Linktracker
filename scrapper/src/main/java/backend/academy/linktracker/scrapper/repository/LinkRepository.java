package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Link;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LinkRepository {

    Link save(Link link);

    Optional<Link> findById(Long id);

    Optional<Link> findByUrl(String url);

    boolean existsByUrl(String url);

    void delete(Long id);

    void deleteAll(Set<Long> ids);

    List<Link> findAll();
}
