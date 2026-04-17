package backend.academy.linktracker.scrapper.clients.stackoverflow;

import backend.academy.linktracker.scrapper.exceptions.ExternalApiException;
import backend.academy.linktracker.scrapper.responses.stackoverflow.QuestionItem;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackExchangePageResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.stackoverflow.StackOverflowCommentResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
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
    private static final String ANSWER_SORT = "activity";
    private static final String COMMENT_SORT = "creation";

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
        return executePagedListRequest(
                joined,
                "question-answers",
                page -> stackoverflowApi.getQuestionAnswers(
                        joined, fromDate, DEFAULT_ORDER, ANSWER_SORT, pageSize, filter, page));
    }

    public List<StackOverflowCommentResponse> getQuestionComments(
            List<Long> ids, Long fromDate, Integer pageSize, String filter) {
        if (ids == null || ids.isEmpty()) {
            log.atWarn().log("Skip StackOverflow request: question ids are empty");
            return List.of();
        }

        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(";"));
        return executePagedListRequest(
                joined,
                "question-comments",
                page -> stackoverflowApi.getQuestionComments(
                        joined, fromDate, DEFAULT_ORDER, COMMENT_SORT, pageSize, filter, page));
    }

    private <T> List<T> executeListRequest(
            String ids, String resource, Supplier<StackExchangePageResponse<T>> request) {
        try {
            StackExchangePageResponse<T> response = request.get();
            validateResponseBody(ids, resource, response, null);
            return response.items();
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ids, resource, ex);
        } catch (RestClientException ex) {
            throw mapRequestException(ids, resource, ex);
        }
    }

    private <T> List<T> executePagedListRequest(
            String ids, String resource, IntFunction<StackExchangePageResponse<T>> request) {
        try {
            List<T> items = new ArrayList<>();
            int page = 1;

            while (true) {
                StackExchangePageResponse<T> response = request.apply(page);
                validateResponseBody(ids, resource, response, page);

                items.addAll(response.items());

                if (!Boolean.TRUE.equals(response.hasMore())) {
                    return items;
                }

                page++;
            }
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ids, resource, ex);
        } catch (RestClientException ex) {
            throw mapRequestException(ids, resource, ex);
        }
    }

    private <T> void validateResponseBody(
            String ids, String resource, StackExchangePageResponse<T> response, Integer page) {
        if (response != null && response.items() != null) {
            return;
        }

        var logBuilder = log.atWarn().addKeyValue("ids", ids).addKeyValue("resource", resource);
        if (page != null) {
            logBuilder = logBuilder.addKeyValue("page", page);
        }
        logBuilder.log("StackOverflow API returned empty body");
        throw new ExternalApiException("StackOverflow API returned empty body for " + resource);
    }

    private ExternalApiException mapResponseException(String ids, String resource, RestClientResponseException ex) {
        log.atWarn()
                .addKeyValue("ids", ids)
                .addKeyValue("resource", resource)
                .addKeyValue("status", ex.getStatusCode().value())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("StackOverflow API returned error status");
        return new ExternalApiException(
                "StackOverflow API returned error status " + ex.getStatusCode().value() + " for " + resource, ex);
    }

    private ExternalApiException mapRequestException(String ids, String resource, RestClientException ex) {
        log.atWarn()
                .addKeyValue("ids", ids)
                .addKeyValue("resource", resource)
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("StackOverflow API request failed");
        return new ExternalApiException("StackOverflow API request failed for " + resource, ex);
    }
}
