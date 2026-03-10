package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.dto.QuestionItem;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StackoverlfowLinkUpdateHandler implements LinkUpdateHandler {

    private final StackoverflowClient stackoverflowClient;

    @Override
    public boolean supports(String url) {
        return parseQuestionId(url).isPresent();
    }

    @Override
    public Optional<Instant> checkUpdate(String url) {
        Optional<Long> questionId = parseQuestionId(url);
        if (questionId.isEmpty()) {
            log.atDebug()
                .addKeyValue("url", url)
                .log("Skip StackOverflow update check: unsupported url");
            return Optional.empty();
        }

        List<QuestionItem> questions = stackoverflowClient.getQuestions(List.of(questionId.get()));
        if (questions.isEmpty()) {
            return Optional.empty();
        }

        return questions.stream()
            .findFirst()
            .flatMap(this::resolveUpdatedAt);
    }

    private Optional<Long> parseQuestionId(String rawUrl) {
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
        if (!"stackoverflow.com".equals(normalizedHost) && !"www.stackoverflow.com".equals(normalizedHost)) {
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
        if (parts.length < 2 || !"questions".equals(parts[0])) {
            return Optional.empty();
        }

        try {
            long questionId = Long.parseLong(parts[1]);
            return questionId > 0 ? Optional.of(questionId) : Optional.empty();
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    private Optional<Instant> resolveUpdatedAt(QuestionItem question) {
        if (question == null || question.lastActivityDate() == null) {
            return Optional.empty();
        }
        return Optional.of(Instant.ofEpochSecond(question.lastActivityDate()));
    }
}
