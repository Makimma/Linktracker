package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Link;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LinkRepository {

    Link save(Link link);

    Link getOrCreate(Link link);

    Optional<Link> findById(Long id);

    Optional<Link> findByUrl(String url);

    boolean existsByUrl(String url);

    void deleteById(Long id);

    void deleteAllByIds(Set<Long> ids);

    List<Link> findAll();

    List<Link> findPageAfterId(int limit, Long lastSeenId);
}
