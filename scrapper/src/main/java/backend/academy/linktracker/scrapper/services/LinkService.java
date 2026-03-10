package backend.academy.linktracker.scrapper.services;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.exceptions.NotFoundException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;

    public Link getLink(String url) {
        return linkRepository.findByUrl(url)
            .orElseThrow(() -> new NotFoundException("Link not found"));
    }

    public Link getLink(Long id) {
        return linkRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Link not found"));
    }

    public Optional<Link> findByUrl(String url) {
        return linkRepository.findByUrl(url);
    }

    public List<Link> getAll() {
        return linkRepository.findAll();
    }

    public Link save(Link link) {
        return linkRepository.save(link);
    }

    public void delete(Link link) {
        linkRepository.delete(link.getId());
    }

}
