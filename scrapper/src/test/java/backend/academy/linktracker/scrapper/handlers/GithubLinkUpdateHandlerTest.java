package backend.academy.linktracker.scrapper.handlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class GithubLinkUpdateHandlerTest {

    private final GithubClient githubClient = Mockito.mock(GithubClient.class);
    private final GithubLinkUpdateHandler handler = new GithubLinkUpdateHandler(githubClient);

    @Test
    void supports_whenUrlIsGithubRepository_thenReturnsTrue() {
        assertThat(handler.supports("https://github.com/user/repo")).isTrue();
        assertThat(handler.supports("https://www.github.com/user/repo/")).isTrue();
    }

    @Test
    void supports_whenUrlIsNotGithubRepository_thenReturnsFalse() {
        assertThat(handler.supports("http://github.com/user/repo")).isFalse();
        assertThat(handler.supports("https://github.com/user/repo/issues")).isFalse();
        assertThat(handler.supports("https://stackoverflow.com/questions/123")).isFalse();
        assertThat(handler.supports("bad-url")).isFalse();
    }

    @Test
    void checkUpdate_whenRepositoryExists_thenReturnsPushedAtFirst() {
        Instant updatedAt = Instant.parse("2026-03-10T10:00:00Z");
        Instant pushedAt = Instant.parse("2026-03-10T11:00:00Z");
        GithubRepositoryResponse response = new GithubRepositoryResponse(
            1L,
            "user/repo",
            "https://github.com/user/repo",
            updatedAt,
            pushedAt
        );
        when(githubClient.getRepository("user", "repo")).thenReturn(Optional.of(response));

        Optional<Instant> result = handler.checkUpdate("https://github.com/user/repo");

        assertThat(result).contains(pushedAt);
        verify(githubClient).getRepository("user", "repo");
    }

    @Test
    void checkUpdate_whenPushedAtMissing_thenFallsBackToUpdatedAt() {
        Instant updatedAt = Instant.parse("2026-03-10T10:00:00Z");
        GithubRepositoryResponse response = new GithubRepositoryResponse(
            1L,
            "user/repo",
            "https://github.com/user/repo",
            updatedAt,
            null
        );
        when(githubClient.getRepository("user", "repo")).thenReturn(Optional.of(response));

        Optional<Instant> result = handler.checkUpdate("https://github.com/user/repo");

        assertThat(result).contains(updatedAt);
    }

    @Test
    void checkUpdate_whenUrlIsInvalid_thenReturnsEmptyWithoutCallingClient() {
        Optional<Instant> result = handler.checkUpdate("https://github.com/user/repo/issues");

        assertThat(result).isEmpty();
        verify(githubClient, never()).getRepository(Mockito.anyString(), Mockito.anyString());
    }
}
