package backend.academy.linktracker.ai.clients.yandex;

import backend.academy.linktracker.ai.dto.YandexGptCompletionRequest;
import backend.academy.linktracker.ai.dto.YandexGptCompletionRequest.CompletionOptions;
import backend.academy.linktracker.ai.dto.YandexGptCompletionRequest.Message;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YandexGptRequestFactory {

    private static final String SYSTEM_ROLE = "system";
    private static final String USER_ROLE = "user";

    private final AiAgentProperties properties;
    private final String summarizationSystemPrompt;

    public YandexGptCompletionRequest create(String description) {
        AiAgentProperties.Summarization settings = properties.getSummarization();
        CompletionOptions options =
                new CompletionOptions(false, settings.getTemperature(), Integer.toString(settings.getMaxTokens()));
        List<Message> messages = List.of(
                new Message(SYSTEM_ROLE, summarizationSystemPrompt.strip()), new Message(USER_ROLE, description));

        return new YandexGptCompletionRequest(settings.modelUri(), options, messages);
    }
}
