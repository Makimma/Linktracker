package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.GithubIssueResponse;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface GithubApi {
    @GetExchange("/repos/{owner}/{repo}")
    GithubRepositoryResponse getRepository(@PathVariable String owner, @PathVariable String repo);

    @GetExchange("/repos/{owner}/{repo}/issues/{issue_number}")
    GithubIssueResponse getIssue(
        @PathVariable String owner,
        @PathVariable String repo,
        @PathVariable("issue_number") Long issueNumber);
}
