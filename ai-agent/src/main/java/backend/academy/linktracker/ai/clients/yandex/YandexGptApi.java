package backend.academy.linktracker.ai.clients.yandex;

import backend.academy.linktracker.ai.dto.YandexGptCompletionRequest;
import backend.academy.linktracker.ai.dto.YandexGptCompletionResponse;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange
public interface YandexGptApi {

    @PostExchange("/foundationModels/v1/completion")
    YandexGptCompletionResponse complete(@RequestBody YandexGptCompletionRequest request);
}
