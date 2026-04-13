package backend.academy.linktracker.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContainersE2ETest extends BaseE2ETest {

    @Test
    void containers_whenStarted_thenAreRunning() {
        assertThat(TELEGRAM_MOCK.isRunning()).isTrue();
        assertThat(BOT.isRunning()).isTrue();
        assertThat(SCRAPPER.isRunning()).isTrue();
        assertThat(POSTGRES.isRunning()).isTrue();
    }
}
