package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import java.time.Instant;
import java.util.ArrayList;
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
    private static final String UPDATED_SORT = "updated";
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
            List<GithubIssueResponse> issues = new ArrayList<>();
            int page = 1;

            while (true) {
                List<GithubIssueResponse> response = githubApi.getRepositoryIssues(
                        owner, repo, ALL_STATES, UPDATED_SORT, DESC_DIRECTION, since, perPage, page);
                if (response == null) {
                    log.atWarn()
                            .addKeyValue("owner", owner)
                            .addKeyValue("repo", repo)
                            .addKeyValue("resource", "issues")
                            .addKeyValue("page", page)
                            .log("GitHub API returned empty body");
                    throw new ExternalApiException("GitHub API returned empty body for issues");
                }

                issues.addAll(response);

                if (perPage == null || response.size() < perPage) {
                    return issues;
                }

                page++;
            }
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401) {
                log.atError()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .addKeyValue("resource", "issues")
                        .log("GitHub authentication failed. Check GITHUB_TOKEN");
                throw new ExternalApiException("GitHub authentication failed", ex);
            }

            if (status == 404) {
                log.atInfo()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .addKeyValue("resource", "issues")
                        .log("GitHub resource not found");
                throw new ExternalApiException("GitHub resource not found", ex);
            }

            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", "issues")
                    .addKeyValue("status", status)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API returned error status");
            throw new ExternalApiException("GitHub API returned error status " + status, ex);
        } catch (RestClientException ex) {
            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("resource", "issues")
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API request failed");
            throw new ExternalApiException("GitHub API request failed", ex);
        }
    }
}
