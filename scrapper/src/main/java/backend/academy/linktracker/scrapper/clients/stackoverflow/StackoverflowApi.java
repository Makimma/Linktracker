package backend.academy.linktracker.scrapper.clients.stackoverflow;

import backend.academy.linktracker.scrapper.responses.QuestionItem;
import backend.academy.linktracker.scrapper.responses.StackOverflowAnswerResponse;
import backend.academy.linktracker.scrapper.responses.StackOverflowCommentResponse;
import backend.academy.linktracker.scrapper.responses.StackExchangePageResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface StackoverflowApi {
    @GetExchange("/questions/{ids}")
    StackExchangePageResponse<QuestionItem> getQuestions(@PathVariable String ids);

    @GetExchange("/questions/{ids}")
    StackExchangePageResponse<QuestionItem> getQuestions(
            @PathVariable String ids, @RequestParam(required = false) String filter);

    @GetExchange("/questions/{ids}/answers")
    StackExchangePageResponse<StackOverflowAnswerResponse> getQuestionAnswers(
            @PathVariable String ids,
            @RequestParam(name = "fromdate", required = false) Long fromDate,
            @RequestParam(required = false) String order,
            @RequestParam(required = false) String sort,
            @RequestParam(name = "pagesize", required = false) Integer pageSize,
            @RequestParam(required = false) String filter);

    @GetExchange("/questions/{ids}/comments")
    StackExchangePageResponse<StackOverflowCommentResponse> getQuestionComments(
            @PathVariable String ids,
            @RequestParam(name = "fromdate", required = false) Long fromDate,
            @RequestParam(required = false) String order,
            @RequestParam(required = false) String sort,
            @RequestParam(name = "pagesize", required = false) Integer pageSize,
            @RequestParam(required = false) String filter);
}
