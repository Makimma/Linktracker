package backend.academy.linktracker.ai.services;

import static backend.academy.linktracker.ai.utils.TextMatcher.containsWholeTerm;
import static backend.academy.linktracker.ai.utils.TextMatcher.normalize;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.utils.TextMatcher;
import com.example.notification.RawLinkUpdateEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateFilter {

    private final AiAgentProperties properties;

    public boolean shouldProcess(RawLinkUpdateEvent event) {
        if (!isStructurallyValid(event)) {
            return false;
        }

        AiAgentProperties.Filtering filtering = properties.getFiltering();
        String description = event.getDescription();

        return hasRequiredLength(description, filtering.getMinLength())
                && doesNotContainStopWords(description, filtering)
                && isNotExcludedAuthor(event.getAuthor(), filtering);
    }

    private boolean isStructurallyValid(RawLinkUpdateEvent event) {
        return event != null
                && event.getEventId() != null
                && !event.getEventId().isBlank()
                && event.getId() > 0
                && event.getUrl() != null
                && !event.getUrl().isBlank()
                && event.getDescription() != null
                && !event.getDescription().isBlank()
                && event.getAuthor() != null
                && !event.getAuthor().isBlank()
                && event.getTgChatIds() != null
                && !event.getTgChatIds().isEmpty();
    }

    private boolean hasRequiredLength(String description, int minLength) {
        return description.trim().length() >= minLength;
    }

    private boolean doesNotContainStopWords(String description, AiAgentProperties.Filtering filtering) {
        String normalizedDescription = normalize(description);
        return filtering.getStopWords().stream()
                .map(TextMatcher::normalize)
                .noneMatch(stopWord -> containsWholeTerm(normalizedDescription, stopWord));
    }

    private boolean isNotExcludedAuthor(String author, AiAgentProperties.Filtering filtering) {
        String normalizedAuthor = normalize(author);
        return filtering.getExcludedAuthors().stream()
                .map(TextMatcher::normalize)
                .noneMatch(normalizedAuthor::equals);
    }
}
