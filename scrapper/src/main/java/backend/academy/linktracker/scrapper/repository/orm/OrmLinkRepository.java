package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrmLinkRepository implements LinkRepository {

    private final JpaLinkStorageRepository jpaLinkStorageRepository;

    @Override
    @Transactional
    public Link save(Link link) {
        return jpaLinkStorageRepository.save(link);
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
    @Transactional
    public void deleteById(Long id) {
        jpaLinkStorageRepository.deleteById(id);
    }

    @Override
    @Transactional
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
                .findAll(PageRequest.of(toPageNumber(limit, offset), limit, Sort.by(Sort.Direction.ASC, "id")))
                .getContent();
    }

    private int toPageNumber(int limit, long offset) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be non-negative");
        }
        if (offset % limit != 0) {
            throw new IllegalArgumentException("offset must be a multiple of limit");
        }

        return Math.toIntExact(offset / limit);
    }
}
