package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import java.util.List;
import java.util.Optional;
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
public class OrmTagRepository implements TagRepository {

    private final JpaTagStorageRepository jpaTagStorageRepository;

    @Override
    @Transactional
    public Tag save(Tag tag) {
        return jpaTagStorageRepository.findByName(tag.getName()).orElseGet(() -> jpaTagStorageRepository.save(tag));
    }

    @Override
    @Transactional
    public List<Tag> saveAll(List<Tag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        return tags.stream().map(this::save).toList();
    }

    @Override
    public Optional<Tag> findById(Long id) {
        return jpaTagStorageRepository.findById(id);
    }

    @Override
    public Optional<Tag> findByName(String name) {
        return jpaTagStorageRepository.findByName(name);
    }

    @Override
    public List<Tag> findAllByNameIn(List<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }

        return jpaTagStorageRepository.findAllByNameInOrderById(names);
    }

    @Override
    public boolean existsByName(String name) {
        return jpaTagStorageRepository.existsByName(name);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        jpaTagStorageRepository.deleteById(id);
    }

    @Override
    public List<Tag> findAll() {
        return jpaTagStorageRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Override
    public List<Tag> findPage(int limit, long offset) {
        return jpaTagStorageRepository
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
