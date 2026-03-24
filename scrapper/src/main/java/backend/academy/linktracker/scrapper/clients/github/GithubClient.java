package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.util.Optional;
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

        try {
            var response = githubApi.getRepository(owner, repo);
            if (response == null) {
                log.atWarn()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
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
                        .log("GitHub authentication failed. Check GITHUB_TOKEN");
                return Optional.empty();
            }

            if (status == 404) {
                log.atInfo()
                        .addKeyValue("owner", owner)
                        .addKeyValue("repo", repo)
                        .log("GitHub repository not found");
                return Optional.empty();
            }

            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("status", status)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API returned error status");
            return Optional.empty();

        } catch (RestClientException ex) {
            log.atWarn()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("GitHub API request failed");
            return Optional.empty();
        }
    }
}
