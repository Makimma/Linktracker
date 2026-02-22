package backend.academy.linktracker.bot.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InMemoryUpdateOffsetRepositoryTest {

    @Test
    void startsWithZeroOffset() {
        InMemoryUpdateOffsetRepository repository = new InMemoryUpdateOffsetRepository();

        assertThat(repository.getOffset()).isZero();
    }

    @Test
    void savesAndReturnsOffset() {
        InMemoryUpdateOffsetRepository repository = new InMemoryUpdateOffsetRepository();

        repository.saveOffset(321);

        assertThat(repository.getOffset()).isEqualTo(321);
    }
}
