package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.prioritization.UpdatePriority;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdatePrioritizer {

    private final AiAgentProperties properties;

    public UpdatePriority prioritize(String description) {
        String normalizedDescription = normalize(description);
        AiAgentProperties.Prioritization prioritization = properties.getPrioritization();

        if (containsAny(normalizedDescription, prioritization.getHighKeywords())) {
            return UpdatePriority.HIGH;
        }
        if (containsAny(normalizedDescription, prioritization.getLowKeywords())) {
            return UpdatePriority.LOW;
        }
        return UpdatePriority.MEDIUM;
    }

    private boolean containsAny(String description, List<String> keywords) {
        return keywords.stream().map(this::normalize).anyMatch(keyword -> containsWholeTerm(description, keyword));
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
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }
}
