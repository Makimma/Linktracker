package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@AllArgsConstructor
public class GithubClient {

    private static final String ALL_STATES = "all";
    private static final String CREATED_SORT = "created";
    private static final String DESC_DIRECTION = "desc";

    private final GithubApi githubApi;

    public List<GithubIssueResponse> getRepositoryIssues(String owner, String repo, Instant since, Integer perPage) {
        if (owner == null || owner.isBlank() || repo == null || repo.isBlank()) {
            log.atWarn()
                    .addKeyValue("ownerProvided", owner != null && !owner.isBlank())
                    .addKeyValue("repoProvided", repo != null && !repo.isBlank())
                    .log("Skip GitHub request: invalid repository coordinates");
            return List.of();
        }

        try {
            List<GithubIssueResponse> response =
                    githubApi.getRepositoryIssues(owner, repo, ALL_STATES, CREATED_SORT, DESC_DIRECTION, since, perPage);
            if (response == null) {
                log.atWarn()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .addKeyValue("resource", "issues")
                        .log("GitHub API returned empty body");
                return List.of();
            }

            return response;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401) {
                log.atError()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .addKeyValue("resource", "issues")
                        .log("GitHub authentication failed. Check GITHUB_TOKEN");
                return List.of();
            }

            if (status == 404) {
                log.atInfo()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .addKeyValue("resource", "issues")
                        .log("GitHub resource not found");
                return List.of();
            }

            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", "issues")
                    .addKeyValue("status", status)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API returned error status");
            return List.of();
        } catch (RestClientException ex) {
            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", "issues")
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API request failed");
            return List.of();
        }
    }
}
