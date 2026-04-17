package backend.academy.linktracker.scrapper.clients.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import backend.academy.linktracker.scrapper.responses.github.GithubUserResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

class GithubClientTest {

    private final GithubApi githubApi = Mockito.mock(GithubApi.class);
    private final GithubClient client = new GithubClient(githubApi);

    @Test
    void getRepositoryIssues_whenIssuesExist_thenReturnsResponse() {
        GithubIssueResponse issue = new GithubIssueResponse(
                1L,
                42L,
                "issue",
                "body",
                "https://github.com/user/repo/issues/42",
                Instant.parse("2026-03-10T10:00:00Z"),
                Instant.parse("2026-03-10T11:00:00Z"),
                new GithubUserResponse("user", "https://github.com/user"),
                null);
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenReturn(List.of(issue));
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 2))
                .thenReturn(List.of());

        List<GithubIssueResponse> result = client.getRepositoryIssues("user", "repo", since, 100);

        assertThat(result).containsExactly(issue);
        verify(githubApi).getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1);
    }

    @Test
    void getRepositoryIssues_whenSeveralPagesExist_thenReturnsCombinedResponse() {
        GithubIssueResponse first = new GithubIssueResponse(
                1L,
                42L,
                "issue-1",
                "body-1",
                "https://github.com/user/repo/issues/42",
                Instant.parse("2026-03-10T10:00:00Z"),
                Instant.parse("2026-03-10T11:00:00Z"),
                new GithubUserResponse("user", "https://github.com/user"),
                null);
        GithubIssueResponse second = new GithubIssueResponse(
                2L,
                43L,
                "issue-2",
                "body-2",
                "https://github.com/user/repo/issues/43",
                Instant.parse("2026-03-10T10:30:00Z"),
                Instant.parse("2026-03-10T11:30:00Z"),
                new GithubUserResponse("user", "https://github.com/user"),
                null);
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 1))
                .thenReturn(List.of(first));
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 2))
                .thenReturn(List.of(second));
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 3))
                .thenReturn(List.of());

        List<GithubIssueResponse> result = client.getRepositoryIssues("user", "repo", since, 1);

        assertThat(result).containsExactly(first, second);
        verify(githubApi).getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 1);
        verify(githubApi).getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 2);
        verify(githubApi).getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 1, 3);
    }

    @Test
    void getRepositoryIssues_whenCoordinatesAreInvalid_thenReturnsEmptyList() {
        assertThat(client.getRepositoryIssues(" ", "repo", Instant.now(), 100)).isEmpty();
        assertThat(client.getRepositoryIssues("user", "", Instant.now(), 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenBodyIsNull_thenThrowsExternalApiException() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenReturn(null);

        assertThatThrownBy(() -> client.getRepositoryIssues("user", "repo", since, 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("empty body");
    }

    @Test
    void getRepositoryIssues_whenUnauthorized_thenThrowsExternalApiException() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenThrow(httpClientError(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> client.getRepositoryIssues("user", "repo", since, 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("authentication failed");
    }

    @Test
    void getRepositoryIssues_whenNotFound_thenThrowsExternalApiException() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getRepositoryIssues("user", "repo", since, 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void getRepositoryIssues_whenServerError_thenThrowsExternalApiException() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThatThrownBy(() -> client.getRepositoryIssues("user", "repo", since, 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("error status 500");
    }

    @Test
    void getRepositoryIssues_whenTransportFails_thenThrowsExternalApiException() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "updated", "desc", since, 100, 1))
                .thenThrow(new RestClientException("down"));

        assertThatThrownBy(() -> client.getRepositoryIssues("user", "repo", since, 100))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("request failed");
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
