package backend.academy.linktracker.scrapper.clients.stackoverflow;

import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackExchangePageResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@RequiredArgsConstructor
public class StackoverflowClient {

    private static final String DEFAULT_ORDER = "desc";
    private static final String DEFAULT_SORT = "creation";

    private final StackoverflowApi stackoverflowApi;

    public List<QuestionItem> getQuestions(List<Long> ids) {
        return getQuestions(ids, null);
    }

    public List<QuestionItem> getQuestions(List<Long> ids, String filter) {
        if (ids == null || ids.isEmpty()) {
            log.atWarn().log("Skip StackOverflow request: question ids are empty");
            return List.of();
        }

        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(";"));
        return executeListRequest(joined, "questions", () -> stackoverflowApi.getQuestions(joined, filter));
    }

    public List<StackOverflowAnswerResponse> getQuestionAnswers(
            List<Long> ids, Long fromDate, Integer pageSize, String filter) {
        if (ids == null || ids.isEmpty()) {
            log.atWarn().log("Skip StackOverflow request: question ids are empty");
            return List.of();
        }

        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(";"));
        return executeListRequest(
                joined,
                "question-answers",
                () -> stackoverflowApi.getQuestionAnswers(
                        joined, fromDate, DEFAULT_ORDER, DEFAULT_SORT, pageSize, filter));
    }

    public List<StackOverflowCommentResponse> getQuestionComments(
            List<Long> ids, Long fromDate, Integer pageSize, String filter) {
        if (ids == null || ids.isEmpty()) {
            log.atWarn().log("Skip StackOverflow request: question ids are empty");
            return List.of();
        }

        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(";"));
        return executeListRequest(
                joined,
                "question-comments",
                () -> stackoverflowApi.getQuestionComments(
                        joined, fromDate, DEFAULT_ORDER, DEFAULT_SORT, pageSize, filter));
    }

    private <T> List<T> executeListRequest(
            String ids, String resource, Supplier<StackExchangePageResponse<T>> request) {
        try {
            StackExchangePageResponse<T> response = request.get();
            if (response == null || response.items() == null) {
                log.atWarn()
                        .addKeyValue("ids", ids)
                        .addKeyValue("resource", resource)
                        .log("StackOverflow API returned empty body");
                throw new ExternalApiException("StackOverflow API returned empty body for " + resource);
            }
            return response.items();
        } catch (RestClientResponseException ex) {
            log.atWarn()
                    .addKeyValue("ids", ids)
                    .addKeyValue("resource", resource)
                    .addKeyValue("status", ex.getStatusCode().value())
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("StackOverflow API returned error status");
            throw new ExternalApiException(
                    "StackOverflow API returned error status "
                            + ex.getStatusCode().value() + " for " + resource,
                    ex);
        } catch (RestClientException ex) {
            log.atWarn()
                    .addKeyValue("ids", ids)
                    .addKeyValue("resource", resource)
                    .addKeyValue("errorMessage", ex.getMessage())
                    .setCause(ex)
                    .log("StackOverflow API request failed");
            throw new ExternalApiException("StackOverflow API request failed for " + resource, ex);
        }
    }
}
