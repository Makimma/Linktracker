package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.GithubIssueResponse;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@AllArgsConstructor
public class GithubClient {

    private final GithubApi githubApi;

    public Optional<GithubRepositoryResponse> getRepository(String owner, String repo) {
        if (owner == null || owner.isBlank() || repo == null || repo.isBlank()) {
            log.atWarn()
                    .addKeyValue("ownerProvided", owner != null && !owner.isBlank())
                    .addKeyValue("repoProvided", repo != null && !repo.isBlank())
                    .log("Skip GitHub request: invalid repository coordinates");
            return Optional.empty();
        }

        return execute(owner, repo, "repository", () -> githubApi.getRepository(owner, repo));
    }

    public Optional<GithubIssueResponse> getIssue(String owner, String repo, Long issueNumber) {
        if (owner == null || owner.isBlank() || repo == null || repo.isBlank() || issueNumber == null) {
            log.atWarn()
                .addKeyValue("ownerProvided", owner != null && !owner.isBlank())
                .addKeyValue("repoProvided", repo != null && !repo.isBlank())
                .addKeyValue("issueNumberProvided", issueNumber)
                .log("Skip GitHub request: invalid repository coordinates");
            return Optional.empty();
        }

        return execute(owner, repo, "issue", () -> githubApi.getIssue(owner, repo, issueNumber));
    }

    private <T> Optional<T> execute(String owner, String repo, String resource, Supplier<T> request) {
        try {
            T response = request.get();
            if (response == null) {
                log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", resource)
                    .log("GitHub API returned empty body");
                return Optional.empty();
            }

            return Optional.of(response);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401) {
                log.atError()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", resource)
                    .log("GitHub authentication failed. Check GITHUB_TOKEN");
                return Optional.empty();
            }

            if (status == 404) {
                log.atInfo()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", resource)
                    .log("GitHub resource not found");
                return Optional.empty();
            }

            log.atWarn()
                .addKeyValue("owner", owner)
                .addKeyValue("repo", repo)
                .addKeyValue("resource", resource)
                .addKeyValue("status", status)
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("GitHub API returned error status");
            return Optional.empty();

        } catch (RestClientException ex) {
            log.atWarn()
                .addKeyValue("owner", owner)
                .addKeyValue("repo", repo)
                .addKeyValue("resource", resource)
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("GitHub API request failed");
            return Optional.empty();
        }
    }
}
