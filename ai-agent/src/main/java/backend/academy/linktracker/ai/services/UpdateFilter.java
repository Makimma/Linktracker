package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import com.example.notification.RawLinkUpdateEvent;
import java.util.Locale;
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
                .map(this::normalize)
                .noneMatch(stopWord -> containsWholeTerm(normalizedDescription, stopWord));
    }

    private boolean isNotExcludedAuthor(String author, AiAgentProperties.Filtering filtering) {
        String normalizedAuthor = normalize(author);
        return filtering.getExcludedAuthors().stream().map(this::normalize).noneMatch(normalizedAuthor::equals);
    }

    private boolean containsWholeTerm(String text, String term) {
        int fromIndex = 0;
        int matchIndex;
        while ((matchIndex = text.indexOf(term, fromIndex)) >= 0) {
            int matchEnd = matchIndex + term.length();
            boolean startsAtBoundary = matchIndex == 0 || !Character.isLetterOrDigit(text.charAt(matchIndex - 1));
            boolean endsAtBoundary = matchEnd == text.length() || !Character.isLetterOrDigit(text.charAt(matchEnd));
            if (startsAtBoundary && endsAtBoundary) {
                return true;
            }
            fromIndex = matchIndex + 1;
        }
        return false;
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).trim();
    }
}
