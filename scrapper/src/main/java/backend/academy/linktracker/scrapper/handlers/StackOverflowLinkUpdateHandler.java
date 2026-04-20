package backend.academy.linktracker.scrapper.handlers;

import static java.util.stream.Stream.concat;

import backend.academy.linktracker.scrapper.clients.stackoverflow.StackoverflowClient;
import backend.academy.linktracker.scrapper.entities.Link;
import backend.academy.linktracker.scrapper.models.DetectedUpdate;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class StackOverflowLinkUpdateHandler implements LinkUpdateHandler {

    private static final String BODY_FILTER = "withbody";
    private static final Pattern HTML_TAGS = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final StackoverflowClient stackoverflowClient;
    private final SchedulerProperties schedulerProperties;

    @Override
    public boolean supports(String url) {
        return parseQuestionId(url).isPresent();
    }

    @Override
    public List<DetectedUpdate> checkUpdates(Link link) {
        Long questionId = parseQuestionId(link.getUrl()).orElseThrow();
        List<QuestionItem> questions = stackoverflowClient.getQuestions(List.of(questionId));
        if (questions.isEmpty()) {
            return List.of();
        }

        QuestionItem question = questions.getFirst();
        String questionTitle = question.title();
        Long fromDate = link.getLastUpdatedAt().getEpochSecond();

        List<DetectedUpdate> answerUpdates = stackoverflowClient
                .getQuestionAnswers(
                        List.of(questionId), fromDate, schedulerProperties.getStackoverflowPageSize(), BODY_FILTER)
                .stream()
                .flatMap(answer -> toDetectedUpdate(answer, questionTitle).stream())
                .toList();

        List<DetectedUpdate> commentUpdates = stackoverflowClient
                .getQuestionComments(
                        List.of(questionId), fromDate, schedulerProperties.getStackoverflowPageSize(), BODY_FILTER)
                .stream()
                .flatMap(comment -> toDetectedUpdate(comment, questionTitle).stream())
                .toList();

        return concat(answerUpdates.stream(), commentUpdates.stream())
                .filter(update -> update.updateTime().isAfter(link.getLastUpdatedAt()))
                .sorted(Comparator.comparing(DetectedUpdate::updateTime))
                .toList();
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

    private Optional<DetectedUpdate> toDetectedUpdate(StackOverflowAnswerResponse answer, String questionTitle) {
        if (answer == null || answer.lastActivityDate() == null) {
            return Optional.empty();
        }

        String author = answer.owner() != null ? answer.owner().displayName() : null;
        return Optional.of(new DetectedUpdate(
                Instant.ofEpochSecond(answer.lastActivityDate()),
                questionTitle,
                author,
                truncatePreview(answer.body()),
                answer.link()));
    }

    private Optional<DetectedUpdate> toDetectedUpdate(StackOverflowCommentResponse comment, String questionTitle) {
        if (comment == null || comment.creationDate() == null) {
            return Optional.empty();
        }

        String author = comment.owner() != null ? comment.owner().displayName() : null;
        return Optional.of(new DetectedUpdate(
                Instant.ofEpochSecond(comment.creationDate()),
                questionTitle,
                author,
                truncatePreview(comment.body()),
                comment.link()));
    }

    private String truncatePreview(String body) {
        if (body == null) {
            return null;
        }

        String sanitized = sanitizePreview(body);
        int previewLimit = schedulerProperties.getPreviewLimit();
        return sanitized.length() <= previewLimit ? sanitized : sanitized.substring(0, previewLimit);
    }

    private String sanitizePreview(String body) {
        String withoutHtml = HTML_TAGS.matcher(body).replaceAll(" ");
        String unescaped = HtmlUtils.htmlUnescape(withoutHtml);
        return WHITESPACE.matcher(unescaped).replaceAll(" ").trim();
    }
}
