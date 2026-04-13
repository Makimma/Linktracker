package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import backend.academy.linktracker.scrapper.entities.Link;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

public abstract class LinkRepositoryTestBase extends IntegrationRepositoryTestBase {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-26T19:11:35.423010Z"), ZoneOffset.UTC);

    @Autowired
    protected LinkRepository linkRepository;

    @Test
    void save_whenLinkIdIsNull_thenInsertLink() {
        Link saved = linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUrl()).isEqualTo("https://example.com");
        assertThat(saved.getLastUpdatedAt()).isNotNull();
        assertThat(linkRepository.findById(saved.getId())).isPresent().get().satisfies(link -> {
            assertThat(link.getId()).isEqualTo(saved.getId());
            assertThat(link.getUrl()).isEqualTo(saved.getUrl());
        });
    }

    @Test
    void findByUrl_whenLinkExists_thenReturnLink() {
        Link saved = linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        assertThat(linkRepository.findByUrl(saved.getUrl())).isPresent().get().satisfies(link -> {
            assertThat(link.getId()).isEqualTo(saved.getId());
            assertThat(link.getUrl()).isEqualTo(saved.getUrl());
        });
    }

    @Test
    void existsByUrl_whenLinkExists_thenReturnTrue() {
        linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        assertThat(linkRepository.existsByUrl("https://example.com")).isTrue();
        assertThat(linkRepository.existsByUrl("https://missing.example.com")).isFalse();
    }

    @Test
    void deleteById_whenLinkExists_thenRemoveLink() {
        Link saved = linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        linkRepository.deleteById(saved.getId());

        assertThat(linkRepository.findById(saved.getId())).isEmpty();
        assertThat(linkRepository.existsByUrl(saved.getUrl())).isFalse();
    }

    @Test
    void save_whenLinkUrlIsDuplicate_thenThrowException() {
        linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> linkRepository.save(
                        new Link("https://example.com", CLOCK.instant().plusSeconds(1))));
    }

    @Test
    void getOrCreate_whenLinkDoesNotExist_thenInsertAndReturnLink() {
        Instant now = CLOCK.instant();

        Link saved = linkRepository.getOrCreate(new Link("https://example.com", now));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUrl()).isEqualTo("https://example.com");
        assertThat(saved.getLastUpdatedAt()).isEqualTo(now);
    }

    @Test
    void getOrCreate_whenLinkAlreadyExists_thenReturnExistingLink() {
        Link existing = linkRepository.save(new Link("https://example.com", CLOCK.instant()));

        Link loaded = linkRepository.getOrCreate(
                new Link("https://example.com", CLOCK.instant().plusSeconds(60)));

        assertThat(loaded.getId()).isEqualTo(existing.getId());
        assertThat(loaded.getUrl()).isEqualTo(existing.getUrl());
        assertThat(linkRepository.findAll()).hasSize(1);
    }

    @Test
    void findPageAfterId_whenCursorIsNull_thenReturnFirstBatch() {
        Link first = linkRepository.save(new Link("https://example-1.com", CLOCK.instant()));
        Link second = linkRepository.save(
                new Link("https://example-2.com", CLOCK.instant().plusSeconds(1)));
        Link third = linkRepository.save(
                new Link("https://example-3.com", CLOCK.instant().plusSeconds(2)));

        List<Link> page = linkRepository.findPageAfterId(2, null);

        assertThat(page).extracting(Link::getId).containsExactly(first.getId(), second.getId());
        assertThat(page).extracting(Link::getUrl).containsExactly(first.getUrl(), second.getUrl());
        assertThat(page).extracting(Link::getId).doesNotContain(third.getId());
    }

    @Test
    void findPageAfterId_whenCursorIsProvided_thenReturnNextBatch() {
        Link first = linkRepository.save(new Link("https://example-1.com", CLOCK.instant()));
        Link second = linkRepository.save(
                new Link("https://example-2.com", CLOCK.instant().plusSeconds(1)));
        Link third = linkRepository.save(
                new Link("https://example-3.com", CLOCK.instant().plusSeconds(2)));

        List<Link> page = linkRepository.findPageAfterId(2, second.getId());

        assertThat(page).hasSize(1);
        assertThat(page.getFirst().getId()).isEqualTo(third.getId());
        assertThat(page.getFirst().getUrl()).isEqualTo(third.getUrl());
        assertThat(page).extracting(Link::getId).doesNotContain(first.getId(), second.getId());
    }
}
