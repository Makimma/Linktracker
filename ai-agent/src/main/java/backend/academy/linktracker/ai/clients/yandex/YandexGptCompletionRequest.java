package backend.academy.linktracker.ai.clients.yandex;

import java.util.List;

public record YandexGptCompletionRequest(String modelUri, CompletionOptions completionOptions, List<Message> messages) {

    public record CompletionOptions(boolean stream, double temperature, String maxTokens) {}

    public record Message(String role, String text) {}
}
