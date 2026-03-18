package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.dto.QuestionItem;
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
public class StackOverflowLinkUpdateHandler implements LinkUpdateHandler {

    private final StackoverflowClient stackoverflowClient;

    @Override
    public boolean supports(String url) {
        return parseQuestionId(url).isPresent();
    }

    @Override
    public Optional<Instant> checkUpdate(String url) {
        Optional<Long> questionId = parseQuestionId(url);
        if (questionId.isEmpty()) {
            log.atDebug().addKeyValue("url", url).log("Skip StackOverflow update check: unsupported url");
            return Optional.empty();
        }

        List<QuestionItem> questions = stackoverflowClient.getQuestions(List.of(questionId.orElseThrow()));
        if (questions.isEmpty()) {
            return Optional.empty();
        }

        return questions.stream().findFirst().flatMap(this::resolveUpdatedAt);
    }

    private Optional<Long> parseQuestionId(String rawUrl) {
        Optional<URI> uri = LinkUriParser.parseHttpsUri(rawUrl);
        if (uri.isEmpty() || !LinkUriParser.hasHost(uri.orElseThrow(), "stackoverflow.com", "www.stackoverflow.com")) {
            return Optional.empty();
        }

        String[] parts = LinkUriParser.normalizedPathParts(uri.orElseThrow()).orElse(null);
        if (parts == null) {
            return Optional.empty();
        }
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
