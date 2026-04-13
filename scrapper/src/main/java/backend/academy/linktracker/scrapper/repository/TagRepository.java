package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Tag;
import java.util.List;
import java.util.Optional;

public interface TagRepository {

    Tag save(Tag tag);

    List<Tag> saveAll(List<Tag> tags);

    Optional<Tag> findById(Long id);

    Optional<Tag> findByName(String name);

    List<Tag> findAllByNameIn(List<String> names);

    boolean existsByName(String name);

    void deleteById(Long id);

    List<Tag> findAll();

    List<Tag> findPage(int limit, long offset);
}
