package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface GithubApi {
    @GetExchange("/repos/{owner}/{repo}/issues")
    List<GithubIssueResponse> getRepositoryIssues(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) Instant since,
            @RequestParam(name = "per_page", required = false) Integer perPage,
            @RequestParam(required = false) Integer page);
}
