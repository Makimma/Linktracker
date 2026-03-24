package backend.academy.linktracker.scrapper.clients.github;

import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface GithubApi {
    @GetExchange("/repos/{owner}/{repo}")
    GithubRepositoryResponse getRepository(@PathVariable String owner, @PathVariable String repo);
}
