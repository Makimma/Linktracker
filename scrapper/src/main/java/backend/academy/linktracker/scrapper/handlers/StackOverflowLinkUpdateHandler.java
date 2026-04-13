package backend.academy.linktracker.scrapper.handlers;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.responses.QuestionItem;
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
    public List<DetectedUpdate> checkUpdates(Link link) {
        Long questionId = parseQuestionId(link.getUrl()).orElseThrow();
        List<QuestionItem> questions = stackoverflowClient.getQuestions(List.of(questionId));

        return questions.stream()
                .findFirst()
                .flatMap(this::toDetectedUpdate)
                .filter(update -> update.updateTime().isAfter(link.getLastUpdatedAt()))
                .map(List::of)
                .orElseGet(List::of);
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

    private Optional<DetectedUpdate> toDetectedUpdate(QuestionItem question) {
        if (question == null || question.lastActivityDate() == null) {
            return Optional.empty();
        }
        String author = question.owner() != null ? question.owner().displayName() : null;
        return Optional.of(new DetectedUpdate(
                Instant.ofEpochSecond(question.lastActivityDate()),
                question.title(),
                author,
                question.body(),
                question.link()));
    }
}
