package backend.academy.linktracker.ai.services;

import static backend.academy.linktracker.ai.utils.TextMatcher.containsWholeTerm;
import static backend.academy.linktracker.ai.utils.TextMatcher.normalize;

import backend.academy.linktracker.ai.prioritization.UpdatePriority;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.utils.TextMatcher;
import java.util.List;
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
        return keywords.stream()
                .map(TextMatcher::normalize)
                .anyMatch(keyword -> containsWholeTerm(description, keyword));
    }
}
