package backend.academy.linktracker.ai.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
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

        private List<@NotBlank String> stopWords = new ArrayList<>();

        private List<@NotBlank String> excludedAuthors = new ArrayList<>();

        @Min(0)
        private int minLength = 0;
    }

    @Getter
    @Setter
    public static class Summarization {

        @Min(0)
        private int threshold = 500;

        @NotBlank
        private String apiKey;

        @NotBlank
        private String folderId;

        @NotBlank
        private String apiUrl = "https://ai.api.cloud.yandex.net";

        @NotBlank
        private String model = "yandexgpt-lite";

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        private double temperature = 0.2;

        @Min(1)
        private int maxTokens = 200;

        @NotNull
        private Duration connectTimeout = Duration.ofSeconds(5);

        @NotNull
        private Duration readTimeout = Duration.ofSeconds(10);

        @NotBlank
        private String promptResource = "classpath:prompts/summarization-system.txt";

        public String modelUri() {
            return "gpt://" + folderId + "/" + model;
        }
    }
}
