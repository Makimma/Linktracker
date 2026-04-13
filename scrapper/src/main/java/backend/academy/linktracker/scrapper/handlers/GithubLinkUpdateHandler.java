package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.net.URI;
import java.time.Instant;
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

    @Override
    public boolean supports(String rawUrl) {
        return parseCoordinates(rawUrl).isPresent();
    }

    @Override
    public List<DetectedUpdate> checkUpdates(Link link) {
        RepoCoordinates value = parseCoordinates(link.getUrl()).orElseThrow();
        return githubClient.getRepository(value.owner(), value.repo())
                .flatMap(this::toDetectedUpdate)
                .filter(update -> update.updateTime().isAfter(link.getLastUpdatedAt()))
                .map(List::of)
                .orElseGet(List::of);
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

    private Optional<DetectedUpdate> toDetectedUpdate(GithubRepositoryResponse response) {
        if (response == null) {
            return Optional.empty();
        }

        Instant eventTime = response.pushedAt() != null ? response.pushedAt() : response.updatedAt();
        if (eventTime == null) {
            return Optional.empty();
        }

        return Optional.of(new DetectedUpdate(eventTime, response.fullName(), null, null, response.htmlUrl()));
    }

    private record RepoCoordinates(String owner, String repo) {}
}
