package backend.academy.linktracker.ai.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {

    @Valid
    private Filtering filtering = new Filtering();

    @Valid
    private Summarization summarization = new Summarization();

    @Getter
    @Setter
    public static class Filtering {

        private List<String> stopWords = new ArrayList<>();

        private List<String> excludedAuthors = new ArrayList<>();

        @Min(0)
        private int minLength = 0;
    }

    @Getter
    @Setter
    public static class Summarization {

        @Min(0)
        private int threshold = 500;
    }
}
