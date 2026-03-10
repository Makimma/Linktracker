package backend.academy.linktracker.scrapper.clients.stackoverflow;

import backend.academy.linktracker.scrapper.dto.QuestionItem;
import java.util.List;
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

    private final StackoverflowApi stackoverflowApi;

    public List<QuestionItem> getQuestions(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            log.atWarn().log("Skip StackOverflow request: question ids are empty");
            return List.of();
        }

        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(";"));

        try {
            var response = stackoverflowApi.getQuestions(joined);
            if (response == null || response.items() == null) {
                log.atWarn()
                    .addKeyValue("ids", joined)
                    .log("StackOverflow API returned empty body");
                return List.of();
            }
            return response.items();
        } catch (RestClientResponseException ex) {
            log.atWarn()
                .addKeyValue("ids", joined)
                .addKeyValue("status", ex.getStatusCode().value())
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("StackOverflow API returned error status");
            return List.of();
        } catch (RestClientException ex) {
            log.atWarn()
                .addKeyValue("ids", joined)
                .addKeyValue("errorMessage", ex.getMessage())
                .setCause(ex)
                .log("StackOverflow API request failed");
            return List.of();
        }
    }
}
