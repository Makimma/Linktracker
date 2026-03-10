package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.github.GithubClient;
import backend.academy.linktracker.scrapper.responses.GithubRepositoryResponse;
import java.net.URI;
import java.time.Instant;
import java.util.Locale;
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
            log.atDebug()
                .addKeyValue("url", url)
                .log("Skip GitHub update check: unsupported url");
            return Optional.empty();
        }

        RepoCoordinates value = coordinates.get();
        return githubClient.getRepository(value.owner(), value.repo())
            .flatMap(this::resolveUpdatedAt);
    }

    private Optional<RepoCoordinates> parseCoordinates(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }

        final URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            return Optional.empty();
        }

        String host = uri.getHost();
        if (host == null) {
            return Optional.empty();
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (!"github.com".equals(normalizedHost) && !"www.github.com".equals(normalizedHost)) {
            return Optional.empty();
        }

        String path = uri.getPath();
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }

        String normalizedPath = path;
        if (normalizedPath.startsWith("/")) {
            normalizedPath = normalizedPath.substring(1);
        }
        if (normalizedPath.endsWith("/")) {
            normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
        }

        String[] parts = normalizedPath.split("/");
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
