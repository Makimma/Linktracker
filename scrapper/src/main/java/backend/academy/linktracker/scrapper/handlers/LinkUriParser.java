package backend.academy.linktracker.scrapper.handlers;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

final class LinkUriParser {

    private LinkUriParser() {}

    static Optional<URI> parseHttpsUri(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }

        final URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }

        return "https".equalsIgnoreCase(uri.getScheme()) ? Optional.of(uri) : Optional.empty();
    }

    static boolean hasHost(URI uri, String... allowedHosts) {
        String host = uri.getHost();
        if (host == null) {
            return false;
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        return Arrays.stream(allowedHosts).anyMatch(normalizedHost::equals);
    }

    static Optional<String[]> normalizedPathParts(URI uri) {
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
        if (normalizedPath.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(normalizedPath.split("/"));
    }
}
