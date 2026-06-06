package backend.academy.linktracker.ai.clients.yandex;

import java.util.List;

public record YandexGptCompletionResponse(CompletionResult result) {

    public record CompletionResult(List<Alternative> alternatives) {}

    public record Alternative(Message message, String status) {}

    public record Message(String role, String text) {}
}
