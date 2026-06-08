package backend.academy.linktracker.ai.services;

import backend.academy.linktracker.ai.clients.SummarizationClient;
import backend.academy.linktracker.ai.exceptions.SummarizationException;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UpdateSummarizer {

    private final AiAgentProperties properties;
    private final SummarizationClient summarizationClient;

    public String summarize(String description) {
        int threshold = properties.getSummarization().getThreshold();
        if (description == null || description.length() <= threshold) {
            return description;
        }

        String summary = summarizationClient.summarize(description);
        if (summary == null || summary.isBlank() || summary.length() >= description.length()) {
            throw new SummarizationException("Summary must be shorter than the source description");
        }

        return summary;
    }
}
