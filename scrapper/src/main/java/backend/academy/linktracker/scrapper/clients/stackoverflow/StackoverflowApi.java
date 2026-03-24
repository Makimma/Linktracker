package backend.academy.linktracker.scrapper.clients.stackoverflow;

import backend.academy.linktracker.scrapper.responses.QuestionItem;
import backend.academy.linktracker.scrapper.responses.StackExchangePageResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface StackoverflowApi {
    @GetExchange("/questions/{ids}")
    StackExchangePageResponse<QuestionItem> getQuestions(@PathVariable String ids);
}
