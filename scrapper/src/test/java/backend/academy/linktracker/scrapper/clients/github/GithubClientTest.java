package backend.academy.linktracker.scrapper.clients.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.responses.GithubIssueResponse;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import backend.academy.linktracker.scrapper.responses.GithubUserResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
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
    void getRepository_whenRepositoryExists_thenReturnsResponse() {
        GithubRepositoryResponse response = new GithubRepositoryResponse(
                1L,
                "user/repo",
                "https://github.com/user/repo",
                Instant.parse("2026-03-10T10:00:00Z"),
                Instant.parse("2026-03-10T11:00:00Z"));
        when(githubApi.getRepository("user", "repo")).thenReturn(response);

        Optional<GithubRepositoryResponse> result = client.getRepository("user", "repo");

        assertThat(result).contains(response);
        verify(githubApi).getRepository("user", "repo");
    }

    @Test
    void getRepository_whenCoordinatesAreInvalid_thenReturnsEmpty() {
        assertThat(client.getRepository(" ", "repo")).isEmpty();
        assertThat(client.getRepository("user", "")).isEmpty();
    }

    @Test
    void getRepository_whenBodyIsNull_thenReturnsEmpty() {
        when(githubApi.getRepository("user", "repo")).thenReturn(null);

        assertThat(client.getRepository("user", "repo")).isEmpty();
    }

    @Test
    void getRepository_whenUnauthorized_thenReturnsEmpty() {
        when(githubApi.getRepository("user", "repo")).thenThrow(httpClientError(HttpStatus.UNAUTHORIZED));

        assertThat(client.getRepository("user", "repo")).isEmpty();
    }

    @Test
    void getRepository_whenNotFound_thenReturnsEmpty() {
        when(githubApi.getRepository("user", "repo")).thenThrow(httpClientError(HttpStatus.NOT_FOUND));

        assertThat(client.getRepository("user", "repo")).isEmpty();
    }

    @Test
    void getRepository_whenServerError_thenReturnsEmpty() {
        when(githubApi.getRepository("user", "repo"))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "server",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8));

        assertThat(client.getRepository("user", "repo")).isEmpty();
    }

    @Test
    void getRepository_whenTransportFails_thenReturnsEmpty() {
        when(githubApi.getRepository("user", "repo")).thenThrow(new RestClientException("down"));

        assertThat(client.getRepository("user", "repo")).isEmpty();
    }

    @Test
    void getIssue_whenIssueExists_thenReturnsResponse() {
        GithubIssueResponse response = new GithubIssueResponse(
                1L,
                42L,
                "issue",
                "body",
                "https://github.com/user/repo/issues/42",
                Instant.parse("2026-03-10T10:00:00Z"),
                Instant.parse("2026-03-10T11:00:00Z"),
                new GithubUserResponse("user", "https://github.com/user"),
                null);
        when(githubApi.getIssue("user", "repo", 42L)).thenReturn(response);

        Optional<GithubIssueResponse> result = client.getIssue("user", "repo", 42L);

        assertThat(result).contains(response);
        verify(githubApi).getIssue("user", "repo", 42L);
    }

    private static HttpClientErrorException httpClientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
}
