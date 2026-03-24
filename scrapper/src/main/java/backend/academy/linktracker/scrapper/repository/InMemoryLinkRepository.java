package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Link;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class InMemoryLinkRepository implements LinkRepository {

    private final AtomicLong idSequence = new AtomicLong(0);
    private final Map<Long, Link> linksById = new HashMap<>();
    private final Map<String, Long> idsByUrl = new HashMap<>();

    @Override
    public Link save(Link link) {
        String urlKey = normalizeUrl(link.getUrl());

        // Check if a link with the same URL already exists and update it instead of creating a new one
        Long existingId = idsByUrl.get(urlKey);
        if (existingId != null) {
            link.setId(existingId);
            linksById.put(existingId, link);
            return link;
        }

        Long id = idSequence.incrementAndGet();
        link.setId(id);

        linksById.put(id, link);
        idsByUrl.put(urlKey, id);

        return link;
    }

    @Override
    public Optional<Link> findById(Long id) {
        return Optional.ofNullable(linksById.get(id));
    }

    @Override
    public Optional<Link> findByUrl(String url) {
        Long id = idsByUrl.get(normalizeUrl(url));
        return id == null ? Optional.empty() : Optional.ofNullable(linksById.get(id));
    }

    @Override
    public boolean existsByUrl(String url) {
        return idsByUrl.containsKey(normalizeUrl(url));
    }

    @Override
    public void delete(Long id) {
        Link removed = linksById.remove(id);
        if (removed != null && removed.getUrl() != null) {
            idsByUrl.remove(normalizeUrl(removed.getUrl()));
        }
    }

    @Override
    public void deleteAll(Set<Long> ids) {
        ids.forEach(this::delete);
    }

    @Override
    public List<Link> findAll() {
        return linksById.values().stream().toList();
    }

    private String normalizeUrl(String url) {
        return url.trim();
    }
}
