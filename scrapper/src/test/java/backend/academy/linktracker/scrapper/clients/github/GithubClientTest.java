package backend.academy.linktracker.scrapper.clients.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenReturn(List.of(issue));

        List<GithubIssueResponse> result = client.getRepositoryIssues("user", "repo", since, 100);

        assertThat(result).containsExactly(issue);
        verify(githubApi).getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100);
    }

    @Test
    void getRepositoryIssues_whenCoordinatesAreInvalid_thenReturnsEmptyList() {
        assertThat(client.getRepositoryIssues(" ", "repo", Instant.now(), 100)).isEmpty();
        assertThat(client.getRepositoryIssues("user", "", Instant.now(), 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenBodyIsNull_thenReturnsEmptyList() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenReturn(null);

        assertThat(client.getRepositoryIssues("user", "repo", since, 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenUnauthorized_thenReturnsEmptyList() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenThrow(httpClientError(HttpStatus.UNAUTHORIZED));

        assertThat(client.getRepositoryIssues("user", "repo", since, 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenNotFound_thenReturnsEmptyList() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThat(client.getRepositoryIssues("user", "repo", since, 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenServerError_thenReturnsEmptyList() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThat(client.getRepositoryIssues("user", "repo", since, 100)).isEmpty();
    }

    @Test
    void getRepositoryIssues_whenTransportFails_thenReturnsEmptyList() {
        Instant since = Instant.parse("2026-03-10T09:00:00Z");
        when(githubApi.getRepositoryIssues("user", "repo", "all", "created", "desc", since, 100))
                .thenThrow(new RestClientException("down"));

        assertThat(client.getRepositoryIssues("user", "repo", since, 100)).isEmpty();
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
