package backend.academy.linktracker.scrapper.handlers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import backend.academy.linktracker.scrapper.responses.github.GithubPullRequestMarkerResponse;
import backend.academy.linktracker.scrapper.responses.github.GithubUserResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class GithubLinkUpdateHandlerTest {

    private final GithubClient githubClient = Mockito.mock(GithubClient.class);
    private final SchedulerProperties schedulerProperties = schedulerProperties();
    private final GithubLinkUpdateHandler handler = new GithubLinkUpdateHandler(githubClient, schedulerProperties);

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
    void fetchUpdates_whenNewIssueExists_thenReturnsDetectedUpdate() {
        Instant createdAt = Instant.parse("2026-03-10T11:00:00Z");
        GithubIssueResponse response = new GithubIssueResponse(
                1L,
                42L,
                "Issue title",
                "Issue body",
                "https://github.com/user/repo/issues/42",
                createdAt,
                createdAt,
                new GithubUserResponse("alice", "https://github.com/alice"),
                null);
        Instant lastUpdatedAt = Instant.parse("2026-03-10T09:00:00Z");
        when(githubClient.getRepositoryIssues("user", "repo", lastUpdatedAt, 100))
                .thenReturn(List.of(response));

        List<DetectedUpdate> result = handler.fetchUpdates(new Link(1L, "https://github.com/user/repo", lastUpdatedAt));

        assertThat(result).singleElement().satisfies(update -> {
            assertThat(update.updateTime()).isEqualTo(createdAt);
            assertThat(update.title()).isEqualTo("Issue title");
            assertThat(update.author()).isEqualTo("alice");
            assertThat(update.preview()).isEqualTo("Issue body");
        });
        verify(githubClient).getRepositoryIssues("user", "repo", lastUpdatedAt, 100);
    }

    @Test
    void fetchUpdates_whenNewPullRequestExists_thenReturnsDetectedUpdate() {
        Instant createdAt = Instant.parse("2026-03-10T11:00:00Z");
        GithubIssueResponse response = new GithubIssueResponse(
                1L,
                42L,
                "PR title",
                "PR body",
                "https://github.com/user/repo/pull/42",
                createdAt,
                createdAt,
                new GithubUserResponse("alice", "https://github.com/alice"),
                new GithubPullRequestMarkerResponse(
                        "https://api.github.com/repos/user/repo/pulls/42", "https://github.com/user/repo/pull/42"));
        Instant lastUpdatedAt = Instant.parse("2026-03-10T09:00:00Z");
        when(githubClient.getRepositoryIssues("user", "repo", lastUpdatedAt, 100))
                .thenReturn(List.of(response));

        List<DetectedUpdate> result = handler.fetchUpdates(new Link(1L, "https://github.com/user/repo", lastUpdatedAt));

        assertThat(result)
                .singleElement()
                .extracting(DetectedUpdate::url)
                .isEqualTo("https://github.com/user/repo/pull/42");
    }

    @Test
    void fetchUpdates_whenIssueIsOlderThanLastFetch_thenReturnsEmptyList() {
        Instant createdAt = Instant.parse("2026-03-10T08:00:00Z");
        Instant lastUpdatedAt = Instant.parse("2026-03-10T09:00:00Z");
        GithubIssueResponse response = new GithubIssueResponse(
                1L,
                42L,
                "Issue title",
                "Issue body",
                "https://github.com/user/repo/issues/42",
                createdAt,
                createdAt,
                new GithubUserResponse("alice", "https://github.com/alice"),
                null);
        when(githubClient.getRepositoryIssues("user", "repo", lastUpdatedAt, 100))
                .thenReturn(List.of(response));

        List<DetectedUpdate> result = handler.fetchUpdates(new Link(1L, "https://github.com/user/repo", lastUpdatedAt));

        assertThat(result).isEmpty();
    }

    @Test
    void fetchUpdates_whenIssueBodyIsLong_thenTruncatesPreviewToLimit() {
        Instant createdAt = Instant.parse("2026-03-10T11:00:00Z");
        Instant lastUpdatedAt = Instant.parse("2026-03-10T09:00:00Z");
        String longBody = "x".repeat(250);
        GithubIssueResponse response = new GithubIssueResponse(
                1L,
                42L,
                "Issue title",
                longBody,
                "https://github.com/user/repo/issues/42",
                createdAt,
                createdAt,
                new GithubUserResponse("alice", "https://github.com/alice"),
                null);
        when(githubClient.getRepositoryIssues("user", "repo", lastUpdatedAt, 100))
                .thenReturn(List.of(response));

        List<DetectedUpdate> result = handler.fetchUpdates(new Link(1L, "https://github.com/user/repo", lastUpdatedAt));

        assertThat(result).singleElement().extracting(DetectedUpdate::preview).isEqualTo("x".repeat(200));
    }

    private static SchedulerProperties schedulerProperties() {
        SchedulerProperties properties = new SchedulerProperties();
        properties.setGithubIssuesPageSize(100);
        properties.setPreviewLimit(200);
        return properties;
    }
}
