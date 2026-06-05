package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateSummarizer {

    private final AiAgentProperties properties;

    public String summarize(String description) {
        int threshold = properties.getSummarization().getThreshold();
        if (description == null || description.length() <= threshold) {
            return description;
        }

        return description.substring(0, threshold).stripTrailing() + "...";
    }
}
