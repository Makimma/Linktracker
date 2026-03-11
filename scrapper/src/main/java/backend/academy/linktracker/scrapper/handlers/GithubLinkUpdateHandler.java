package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.net.URI;
import java.time.Instant;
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
    public Optional<Instant> checkUpdate(String url) {
        Optional<RepoCoordinates> coordinates = parseCoordinates(url);
        if (coordinates.isEmpty()) {
            log.atDebug().addKeyValue("url", url).log("Skip GitHub update check: unsupported url");
            return Optional.empty();
        }

        RepoCoordinates value = coordinates.orElseThrow();
        return githubClient.getRepository(value.owner(), value.repo()).flatMap(this::resolveUpdatedAt);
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

    private Optional<Instant> resolveUpdatedAt(GithubRepositoryResponse response) {
        if (response == null) {
            return Optional.empty();
        }

        if (response.pushedAt() != null) {
            return Optional.of(response.pushedAt());
        }

        return Optional.ofNullable(response.updatedAt());
    }

    private record RepoCoordinates(String owner, String repo) {}
}
