package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LinkService {

    private final LinkRepository linkRepository;

    public Link getLink(String url) {
        return linkRepository.findByUrl(url).orElseThrow(() -> new NotFoundException("Link not found: url=" + url));
    }

    public Link getLink(Long id) {
        return linkRepository.findById(id).orElseThrow(() -> new NotFoundException("Link not found: id=" + id));
    }

    public Optional<Link> findByUrl(String url) {
        return linkRepository.findByUrl(url);
    }

    public List<Link> getAll() {
        return linkRepository.findAll();
    }

    @Transactional
    public Link save(Link link) {
        return linkRepository.save(link);
    }

    @Transactional
    public Link getOrCreate(Link link) {
        return linkRepository.getOrCreate(link);
    }

    @Transactional
    public void delete(Link link) {
        linkRepository.deleteById(link.getId());
    }

    @Transactional
    public void deleteAllByIds(Set<Long> ids) {
        linkRepository.deleteAllByIds(ids);
    }

    public List<Link> getPageAfterId(int limit, Long lastSeenId) {
        return linkRepository.findPageAfterId(limit, lastSeenId);
    }
}
