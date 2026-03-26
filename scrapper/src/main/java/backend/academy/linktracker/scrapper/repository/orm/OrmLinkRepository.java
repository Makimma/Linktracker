package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class OrmLinkRepository implements LinkRepository {

    private final JpaLinkStorageRepository jpaLinkStorageRepository;

    @Override
    public Link save(Link link) {
        return jpaLinkStorageRepository.save(link);
    }

    @Override
    public Link getOrCreate(Link link) {
        return jpaLinkStorageRepository.findByUrl(link.getUrl()).orElseGet(() -> saveOrLoadExisting(link));
    }

    @Override
    public Optional<Link> findById(Long id) {
        return jpaLinkStorageRepository.findById(id);
    }

    @Override
    public Optional<Link> findByUrl(String url) {
        return jpaLinkStorageRepository.findByUrl(url);
    }

    @Override
    public boolean existsByUrl(String url) {
        return jpaLinkStorageRepository.existsByUrl(url);
    }

    @Override
    public void deleteById(Long id) {
        jpaLinkStorageRepository.deleteById(id);
    }

    @Override
    public void deleteAllByIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        jpaLinkStorageRepository.deleteAllByIdInBatch(ids);
    }

    @Override
    public List<Link> findAll() {
        return jpaLinkStorageRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Override
    public List<Link> findPage(int limit, long offset) {
        return jpaLinkStorageRepository
                .findAll(OrmPageUtils.pageRequest(limit, offset))
                .getContent();
    }

    private Link saveOrLoadExisting(Link link) {
        try {
            return jpaLinkStorageRepository.saveAndFlush(link);
        } catch (DataIntegrityViolationException exception) {
            return jpaLinkStorageRepository.findByUrl(link.getUrl()).orElseThrow(() -> exception);
        }
    }
}
