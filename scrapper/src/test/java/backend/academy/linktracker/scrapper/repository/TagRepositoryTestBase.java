package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.entities.Tag;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class TagRepositoryTestBase extends IntegrationRepositoryTestBase {

    @Autowired
    protected TagRepository tagRepository;

    @Test
    void save_whenTagDoesNotExist_thenInsertTag() {
        Tag saved = tagRepository.save(new Tag("java"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("java");
        assertThat(tagRepository.findById(saved.getId()))
                .isPresent()
                .get()
                .satisfies(tag -> assertThat(tag.getName()).isEqualTo("java"));
    }

    @Test
    void save_whenTagNameAlreadyExists_thenReuseExistingTag() {
        Tag first = tagRepository.save(new Tag("java"));
        Tag second = tagRepository.save(new Tag("java"));

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(tagRepository.findAll()).hasSize(1);
    }

    @Test
    void findAllByNameIn_whenTagsExist_thenReturnMatchingTags() {
        Tag java = tagRepository.save(new Tag("java"));
        Tag spring = tagRepository.save(new Tag("spring"));
        tagRepository.save(new Tag("kotlin"));

        List<Tag> tags = tagRepository.findAllByNameIn(List.of("spring", "java"));

        assertThat(tags)
                .extracting(Tag::getId)
                .containsExactly(java.getId(), spring.getId());
    }

    @Test
    void saveAll_whenTagsAreProvided_thenPersistAllTags() {
        List<Tag> tags = tagRepository.saveAll(List.of(new Tag("java"), new Tag("spring")));

        assertThat(tags).hasSize(2);
        assertThat(tagRepository.findAll())
                .extracting(Tag::getName)
                .containsExactly("java", "spring");
    }

    @Test
    void existsByName_whenTagExists_thenReturnTrue() {
        tagRepository.save(new Tag("java"));

        assertThat(tagRepository.existsByName("java")).isTrue();
        assertThat(tagRepository.existsByName("spring")).isFalse();
    }

    @Test
    void deleteById_whenTagExists_thenRemoveTag() {
        Tag saved = tagRepository.save(new Tag("java"));

        tagRepository.deleteById(saved.getId());

        assertThat(tagRepository.findById(saved.getId())).isEmpty();
        assertThat(tagRepository.existsByName("java")).isFalse();
    }

    @Test
    void findPage_whenOffsetIsShifted_thenReturnNextBatch() {
        tagRepository.save(new Tag("java"));
        tagRepository.save(new Tag("spring"));
        Tag kotlin = tagRepository.save(new Tag("kotlin"));

        List<Tag> page = tagRepository.findPage(2, 2);

        assertThat(page).hasSize(1);
        assertThat(page.getFirst().getId()).isEqualTo(kotlin.getId());
        assertThat(page.getFirst().getName()).isEqualTo("kotlin");
    }
}
