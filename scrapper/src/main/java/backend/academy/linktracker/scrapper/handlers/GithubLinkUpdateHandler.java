package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.responses.github.GithubIssueResponse;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GithubLinkUpdateHandler implements LinkUpdateHandler {

    private final GithubClient githubClient;
    private final SchedulerProperties schedulerProperties;

    @Override
    public boolean supports(String rawUrl) {
        return parseCoordinates(rawUrl).isPresent();
    }

    @Override
    public List<DetectedUpdate> checkUpdates(Link link) {
        RepoCoordinates value = parseCoordinates(link.getUrl()).orElseThrow();
        return githubClient
                .getRepositoryIssues(
                        value.owner(),
                        value.repo(),
                        link.getLastUpdatedAt(),
                        schedulerProperties.getGithubIssuesPageSize())
                .stream()
                .flatMap(issue -> toDetectedUpdate(issue).stream())
                .filter(update -> update.updateTime().isAfter(link.getLastUpdatedAt()))
                .sorted(Comparator.comparing(DetectedUpdate::updateTime))
                .toList();
    }

    private Optional<RepoCoordinates> parseCoordinates(String rawUrl) {
        Optional<URI> uri = LinkUriParser.parseHttpsUri(rawUrl);
        if (uri.isEmpty() || !LinkUriParser.hasHost(uri.orElseThrow(), "github.com", "www.github.com")) {
            return Optional.empty();
        }

        String[] parts = LinkUriParser.normalizedPathParts(uri.orElseThrow()).orElse(null);
        if (parts == null) {
            return Optional.empty();
        }
        if (parts.length != 2) {
            return Optional.empty();
        }

        String owner = parts[0];
        String repo = parts[1];
        if (owner.isBlank() || repo.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(new RepoCoordinates(owner, repo));
    }

    private Optional<DetectedUpdate> toDetectedUpdate(GithubIssueResponse issue) {
        if (issue == null || issue.updatedAt() == null) {
            return Optional.empty();
        }

        String author = issue.user() != null ? issue.user().login() : null;
        return Optional.of(new DetectedUpdate(
                issue.updatedAt(), issue.title(), author, truncatePreview(issue.body()), issue.htmlUrl()));
    }

    private String truncatePreview(String body) {
        if (body == null) {
            return null;
        }

        int previewLimit = schedulerProperties.getPreviewLimit();
        return body.length() <= previewLimit ? body : body.substring(0, previewLimit);
    }

    private record RepoCoordinates(String owner, String repo) {}
}
