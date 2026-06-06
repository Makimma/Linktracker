package backend.academy.linktracker.ai.clients;

import backend.academy.linktracker.ai.clients.yandex.YandexGptApi;
import backend.academy.linktracker.ai.clients.yandex.YandexGptCompletionRequest;
import backend.academy.linktracker.ai.clients.yandex.YandexGptCompletionResponse;
import backend.academy.linktracker.ai.clients.yandex.YandexGptRequestFactory;
import backend.academy.linktracker.ai.exceptions.SummarizationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YandexGptSummarizationClient implements SummarizationClient {

    private final YandexGptApi yandexGptApi;
    private final YandexGptRequestFactory requestFactory;

    @Override
    public String summarize(String description) {
        YandexGptCompletionRequest request = requestFactory.create(description);
        YandexGptCompletionResponse response = yandexGptApi.complete(request);
        String summary = extractSummary(response);
        if (summary == null || summary.isBlank()) {
            throw new SummarizationException("YandexGPT returned an empty summary");
        }

        return summary.strip();
    }

    private String extractSummary(YandexGptCompletionResponse response) {
        if (response == null
                || response.result() == null
                || response.result().alternatives() == null
                || response.result().alternatives().isEmpty()
                || response.result().alternatives().getFirst().message() == null) {
            return null;
        }

        return response.result().alternatives().getFirst().message().text();
    }
}
