package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.entities.Tag;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.repository.orm.utils.OrmPageUtils;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class OrmTagRepository implements TagRepository {

    private final JpaTagStorageRepository jpaTagStorageRepository;

    @Override
    public Tag save(Tag tag) {
        return jpaTagStorageRepository.findByName(tag.getName()).orElseGet(() -> saveOrLoadExisting(tag));
    }

    @Override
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
                .findAll(OrmPageUtils.pageRequest(limit, offset))
                .getContent();
    }

    private Tag saveOrLoadExisting(Tag tag) {
        try {
            return jpaTagStorageRepository.saveAndFlush(tag);
        } catch (DataIntegrityViolationException exception) {
            return jpaTagStorageRepository.findByName(tag.getName()).orElseThrow(() -> exception);
        }
    }
}
